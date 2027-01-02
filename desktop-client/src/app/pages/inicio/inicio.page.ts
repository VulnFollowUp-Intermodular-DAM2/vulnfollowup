import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
    IonButton,
    IonContent,
    IonIcon
} from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
    alertCircleOutline,
    barChartOutline,
    cloudUploadOutline,
    documentTextOutline,
    refreshOutline,
    serverOutline,
    shieldCheckmarkOutline,
    warningOutline
} from 'ionicons/icons';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { traducirErrorHttp } from '../../core/utils/http-error.util';
import { ContratoResponseDto, HallazgoResponseDto } from '../../models';
import { ActivosService } from '../../services/activos.service';
import { ContratosService } from '../../services/contratos.service';
import { HallazgosService } from '../../services/hallazgos.service';
import { RoleBannerComponent } from '../../shared/role-banner/role-banner.component';
import { StateBoxComponent } from '../../shared/state-box/state-box.component';
import { StatusBadgeComponent } from '../../shared/status-badge/status-badge.component';



// Mapa de prioridad:
// para ordenar de más grave a menos grave; alfabéticamente ALTA iría antes que URGENTE.

const ORDEN_PRIORIDAD: Record<string, number> = {
    URGENTE: 0,
    ALTA: 1,
    MEDIA: 2,
    BAJA: 3
};

/**
 * Pantalla principal (/inicio) que sustituye el salto directo a /activos tras el login.
 * Muestra un resumen de solo lectura: KPIs de hallazgos, activos críticos, alertas DORA
 * a 30 días, hallazgos prioritarios y accesos directos adaptados al rol actual.
 */

@Component({
    selector: 'app-inicio',
    standalone: true,
    imports: [
        RouterLink,
        IonButton,
        IonContent,
        IonIcon,
        RoleBannerComponent,
        StateBoxComponent,
        StatusBadgeComponent
    ],
    templateUrl: './inicio.page.html',
    styleUrl: './inicio.page.scss'
})
export class InicioPage implements OnInit {
    readonly authService = inject(AuthService);
    private readonly hallazgosService = inject(HallazgosService);
    private readonly activosService = inject(ActivosService);
    private readonly contratosService = inject(ContratosService);

    // Estado de carga y error de la petición conjunta; alimenta al componente compartido <app-state-box>.

    readonly cargando = signal(true);
    readonly errorMensaje = signal<string | null>(null);
    readonly errorReintentable = signal(false);

    // Datos recibidos del backend. readonly evita reasignar la referencia del signal,
    // pero su valor interno sí se actualiza usando .set(...).

    readonly hallazgos = signal<HallazgoResponseDto[]>([]);
    readonly totalActivosCriticos = signal(0);
    readonly alertasDora = signal<ContratoResponseDto[]>([]);


    // KPIs derivados reactivamente sobre hallazgos() para evitar 4 peticiones HTTP adicionales.
    readonly kpiAbiertos = computed(() => this.contarPorEstado('ABIERTO'));
    readonly kpiEnRevision = computed(() => this.contarPorEstado('EN_REVISION'));
    readonly kpiEnRemediacion = computed(() => this.contarPorEstado('EN_REMEDIACION'));
    readonly kpiResueltos = computed(() => this.contarPorEstado('RESUELTO'));

    // Filtra hallazgos activos (excluye resueltos y falsos positivos), ordena por gravedad
    // usando ORDEN_PRIORIDAD (?? 9 como respaldo) y toma los 5 más urgentes.

    readonly hallazgosPrioritarios = computed(() =>
        this.hallazgos()
            .filter((h) => h.estado !== 'RESUELTO' && h.estado !== 'FALSO_POSITIVO')
            .sort((a, b) => (ORDEN_PRIORIDAD[a.prioridad] ?? 9) - (ORDEN_PRIORIDAD[b.prioridad] ?? 9))
            .slice(0, 5)
    );

    // En Ionic 9 standalone registramos explícitamente solo los iconos que usa esta pantalla.
    constructor() {
        addIcons({
            alertCircleOutline,
            barChartOutline,
            cloudUploadOutline,
            documentTextOutline,
            refreshOutline,
            serverOutline,
            shieldCheckmarkOutline,
            warningOutline
        });
    }

    ngOnInit(): void {
        this.cargarResumen();
    }

    // Lanza las 3 consultas HTTP en paralelo con forkJoin y espera a que terminen todas
    // antes de actualizar la vista. El subscribe() es lo que ejecuta realmente las peticiones.

    cargarResumen(): void {
        this.cargando.set(true);
        this.errorMensaje.set(null);
        this.errorReintentable.set(false);

        forkJoin({
            hallazgos: this.hallazgosService.listar(),
            activosCriticos: this.activosService.listar('CRITICA'),
            alertasDora: this.contratosService.obtenerAlertasDora(30)
        }).subscribe({
            next: ({ hallazgos, activosCriticos, alertasDora }) => {
                this.hallazgos.set(hallazgos);
                this.totalActivosCriticos.set(activosCriticos.length);
                this.alertasDora.set(alertasDora);
                this.cargando.set(false);
            },
            error: (err) => {
                const traducido = traducirErrorHttp(err);
                this.errorMensaje.set(traducido.mensaje);
                this.errorReintentable.set(traducido.reintentable);
                this.cargando.set(false);
            }
        });
    }

    // Cuenta en memoria cuántos hallazgos coinciden con el estado indicado.

    private contarPorEstado(estado: string): number {
        return this.hallazgos().filter((h) => h.estado === estado).length;
    }
}
