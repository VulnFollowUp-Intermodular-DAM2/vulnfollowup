package com.vulnfollowup.backend.config.bootstrap;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cargador de configuración externa de infraestructura para la fase temprana de arranque (bootstrap).
 * <p>
 * Localiza {@code infra-config/infraestructura.xml} (o la ruta definida en {@code VULNFOLLOWUP_INFRA_CONFIG}),
 * ejecuta una validación estricta (fail-fast) contra {@code infraestructura.xsd} con protección OWASP
 * anti-XXE y lee las contraseñas desde los ficheros externos en {@code secrets/} sin registrarlas en consola.
 * </p>
 * <p>
 * Mapea los parámetros de red, certificado TLS (PKCS#12) y base de datos a propiedades de Spring
 * ({@code server.port}, {@code server.ssl.*} y {@code app.db.*}) para que {@link XMLEnvironmentPostProcessor}
 * configure Tomcat en HTTPS y el pool HikariCP antes de inicializar los beans de la aplicación.
 * </p>
 */
public class XMLConfigurationLoader {


    private static final String ENV_CONFIG_PATH = "VULNFOLLOWUP_INFRA_CONFIG";
    private static final String DEFAULT_XML_REL = "infra-config/infraestructura.xml";
    private static final String DEFAULT_XSD_NAME = "infraestructura.xsd";

    /**
     * Localiza, valida contra su esquema XSD y lee el descriptor {@code infraestructura.xml} junto con
     * los ficheros de secretos externos para construir las propiedades iniciales de Spring Boot.
     *
     * @return mapa ordenado de propiedades para servidor HTTPS/TLS y pool JDBC HikariCP.
     * @throws IllegalStateException si falta el XML/XSD, falla la validación XSD, el XML es inválido o no existe algún secreto requerido.
     */
    public Map<String, Object> loadProperties() {
        Path workingDir = Path.of("").toAbsolutePath().normalize();
        System.out.println("[XML-BOOTSTRAP] Directorio actual: " + workingDir);

        Path xmlPath = resolveXmlPath(workingDir);
        Path xsdPath = xmlPath.getParent().resolve(DEFAULT_XSD_NAME).normalize();
        Path projectRoot = xmlPath.getParent().getParent() != null
            ? xmlPath.getParent().getParent().normalize()
            : workingDir;

        if (!Files.isRegularFile(xsdPath)) {
            throw new IllegalStateException("No se encontró el esquema XSD en: " + xsdPath);
        }

        validateXmlAgainstXsd(xmlPath, xsdPath);
        Document doc = parseXmlSecurely(xmlPath);

        Map<String, Object> props = new LinkedHashMap<>();

        // 1. Aplicación
        Element appEl = requiredChild(doc.getDocumentElement(), "aplicacion");
        props.put("spring.application.name", requiredText(appEl, "nombre"));

        // 2. Servidor y HTTPS/TLS
        Element servidorEl = requiredChild(doc.getDocumentElement(), "servidor");
        props.put("server.port", requiredText(servidorEl, "puerto"));

        Element sslEl = requiredChild(servidorEl, "ssl");
        boolean sslEnabled = Boolean.parseBoolean(requiredText(sslEl, "enabled"));
        props.put("server.ssl.enabled", sslEnabled);

        if (sslEnabled) {
            String rawKeyStore = requiredText(sslEl, "key-store");
            String resolvedKeyStore = resolveKeyStoreLocation(projectRoot, rawKeyStore);
            String ksPasswordFile = requiredText(sslEl, "key-store-passwordFile");
            String ksPassword = readSecretFile(projectRoot, ksPasswordFile);

            props.put("server.ssl.key-store", resolvedKeyStore);
            props.put("server.ssl.key-store-password", ksPassword);
            props.put("server.ssl.key-store-type", requiredText(sslEl, "key-store-type"));
            props.put("server.ssl.key-alias", requiredText(sslEl, "key-alias"));
            props.put("server.ssl.protocol", requiredText(sslEl, "protocol"));
        }

        // 3. Base de datos (JDBC + HikariCP -> DbProperties)
        Element bdEl = requiredChild(doc.getDocumentElement(), "baseDatos");
        String motor = requiredText(bdEl, "motor").toUpperCase();
        String host = requiredText(bdEl, "host");
        String puerto = requiredText(bdEl, "puerto");
        String nombre = requiredText(bdEl, "nombre");
        String usuario = requiredText(bdEl, "usuario");
        String dbPasswordFile = requiredText(bdEl, "passwordFile");
        boolean dbSsl = Boolean.parseBoolean(requiredText(bdEl, "ssl"));
        String dbPassword = readSecretFile(projectRoot, dbPasswordFile);

        String jdbcUrl = buildJdbcUrl(motor, host, puerto, nombre, dbSsl);

        props.put("app.db.url", jdbcUrl);
        props.put("app.db.host", host);
        props.put("app.db.port", Integer.parseInt(puerto));
        props.put("app.db.name", nombre);
        props.put("app.db.user", usuario);
        props.put("app.db.password", dbPassword);

        System.out.println("[XML-BOOTSTRAP] Infraestructura cargada y validada desde: " + xmlPath);
        return props;
    }

    private Path resolveXmlPath(Path workingDir) {
        String customPath = System.getProperty(ENV_CONFIG_PATH, System.getenv(ENV_CONFIG_PATH));
        if (customPath != null && !customPath.isBlank()) {
            Path p = Path.of(customPath).toAbsolutePath().normalize();
            if (Files.isRegularFile(p)) {
                return p;
            }
            throw new IllegalStateException("VULNFOLLOWUP_INFRA_CONFIG apunta a un archivo inexistente: " + p);
        }

        Path fromCurrent = workingDir.resolve(DEFAULT_XML_REL).normalize();
        if (Files.isRegularFile(fromCurrent)) {
            return fromCurrent;
        }

        Path fromParent = workingDir.resolve("..").resolve(DEFAULT_XML_REL).normalize();
        if (Files.isRegularFile(fromParent)) {
            return fromParent;
        }

        throw new IllegalStateException(
            "No se encontró " + DEFAULT_XML_REL + " ni en " + fromCurrent + " ni en " + fromParent);
    }

    private void validateXmlAgainstXsd(Path xmlPath, Path xsdPath) {
        try {
            SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

            Schema schema = schemaFactory.newSchema(xsdPath.toFile());
            Validator validator = schema.newValidator();
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validator.setErrorHandler(new ErrorHandler() {
                @Override
                public void warning(SAXParseException e) throws SAXException {
                    throw e;
                }

                @Override
                public void error(SAXParseException e) throws SAXException {
                    throw e;
                }

                @Override
                public void fatalError(SAXParseException e) throws SAXException {
                    throw e;
                }
            });

            validator.validate(new StreamSource(xmlPath.toFile()));
        } catch (SAXException | IOException e) {
            throw new IllegalStateException(
                "Error de validación XSD en " + xmlPath + ": " + e.getMessage(), e);
        }
    }

    private Document parseXmlSecurely(Path xmlPath) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(xmlPath.toFile());
            doc.getDocumentElement().normalize();
            return doc;
        } catch (Exception e) {
            throw new IllegalStateException("Error al parsear XML " + xmlPath + ": " + e.getMessage(), e);
        }
    }

    private String resolveKeyStoreLocation(Path projectRoot, String rawPath) {
        if (rawPath.startsWith("classpath:") || rawPath.startsWith("file:")) {
            return rawPath;
        }
        Path candidate = Path.of(rawPath);
        Path resolved = candidate.isAbsolute()
            ? candidate.normalize()
            : projectRoot.resolve(candidate).normalize();
        if (!Files.isRegularFile(resolved)) {
            throw new IllegalStateException(
                "No se encontró el keystore TLS en: " + resolved
                    + ". Ejecuta scripts/generar-certificado-dev.ps1 (o .sh).");
        }
        return resolved.toUri().toString();
    }

    private String readSecretFile(Path projectRoot, String relativeOrAbsolutePath) {
        Path candidate = Path.of(relativeOrAbsolutePath);
        Path secretPath = candidate.isAbsolute()
            ? candidate.normalize()
            : projectRoot.resolve(candidate).normalize();

        System.out.println("[XML-BOOTSTRAP] Ruta del secreto: " + secretPath);

        if (!Files.isRegularFile(secretPath)) {
            throw new IllegalStateException(
                "No existe el archivo de secreto requerido: " + secretPath
                    + ". Consulta secrets/SECRETS.md.");
        }
        try {
            String value = Files.readString(secretPath, StandardCharsets.UTF_8).trim();
            if (value.isEmpty()) {
                throw new IllegalStateException("El archivo de secreto está vacío: " + secretPath);
            }
            return value;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el archivo de secreto: " + secretPath, e);
        }
    }

    private String buildJdbcUrl(String motor, String host, String puerto, String nombre, boolean ssl) {
        if ("POSTGRESQL".equals(motor)) {
            String base = "jdbc:postgresql://" + host + ":" + puerto + "/" + nombre;
            return ssl ? base + "?sslmode=require" : base;
        }
        if ("MYSQL".equals(motor)) {
            return "jdbc:mysql://" + host + ":" + puerto + "/" + nombre + "?useSSL=" + ssl;
        }
        throw new IllegalStateException("Motor de base de datos no soportado: " + motor);
    }

    private Element requiredChild(Element parent, String tagName) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() == 0) {
            throw new IllegalStateException("Falta la etiqueta obligatoria <" + tagName + "> en infraestructura.xml");
        }
        return (Element) list.item(0);
    }

    private String requiredText(Element parent, String tagName) {
        String text = requiredChild(parent, tagName).getTextContent();
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalStateException("La etiqueta <" + tagName + "> está vacía en infraestructura.xml");
        }
        return text.trim();
    }
}


