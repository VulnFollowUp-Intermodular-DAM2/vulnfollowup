import { Component, computed, input } from '@angular/core';

// Mapa fijo estado/severidad -> clase CSS global de styles.scss (contraste WCAG 2.1 AA).
const CLASES_ESTADO: Record<string, string> = {
  // Severidades CVSS y criticidad de activos/proveedores
  CRITICA: 'vfu-sev-critica',
  URGENTE: 'vfu-sev-critica',
  ALTA: 'vfu-sev-alta',
  MEDIA: 'vfu-sev-media',
  BAJA: 'vfu-sev-baja',
  INFORMATIVA: 'vfu-sev-informativa',

  // Estados de hallazgos (V003)
  ABIERTO: 'vfu-sev-critica',
  EN_REVISION: 'vfu-sev-media',
  EN_REMEDIACION: 'vfu-sev-baja',
  RESUELTO: 'vfu-status-activo',
  FALSO_POSITIVO: 'vfu-sev-informativa',
  RIESGO_ACEPTADO: 'vfu-sev-alta',

  // Estados DORA, activos, proveedores, contratos, lotes e informes
  ACTIVO: 'vfu-status-activo',
  VIGENTE: 'vfu-status-activo',
  COMPLETADO: 'vfu-status-activo',
  PROXIMO_A_VENCER: 'vfu-sev-media',
  EN_PROCESO: 'vfu-sev-baja',
  EN_COLA: 'vfu-sev-media',
  VENCIDO: 'vfu-sev-critica',
  FALLIDO: 'vfu-sev-critica',
  INACTIVO: 'vfu-status-inactivo',
  RECHAZADO: 'vfu-sev-critica'
};

/**
 * Etiqueta semántica reutilizable (shared/) para severidades CVSS, estados de hallazgos,
 * alertas DORA, lotes de importación e informes. Reutiliza los estilos globales .vfu-badge
 * y .vfu-sev-* / .vfu-status-* definidos en styles.scss.
 */
@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `<span [class]="claseCss()">{{ etiqueta() }}</span>`
})
export class StatusBadgeComponent {
  readonly valor = input.required<string>();
  readonly texto = input<string>();

  readonly claseCss = computed(() => {
    const clave = this.valor().trim().toUpperCase();
    return `vfu-badge ${CLASES_ESTADO[clave] ?? 'vfu-sev-informativa'}`;
  });

  readonly etiqueta = computed(() => {
    const personalizado = this.texto()?.trim();
    if (personalizado) {
      return personalizado;
    }
    return this.valor().replace(/_/g, ' ');
  });
}
