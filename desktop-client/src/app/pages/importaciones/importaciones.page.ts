import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { IonButton, IonContent, IonIcon } from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  alertCircleOutline,
  closeOutline,
  cloudUploadOutline,
  documentTextOutline,
  refreshOutline
} from 'ionicons/icons';
import { Subscription, interval, switchMap } from 'rxjs';
import { traducirErrorHttp } from '../../core/utils/http-error.util';
import { NotificacionService } from '../../core/utils/notificacion.service';
import { ImportacionLoteResponseDto } from '../../models';
import { ImportacionesService } from '../../services/importaciones.service';
import { StateBoxComponent } from '../../shared/state-box/state-box.component';
import { StatusBadgeComponent } from '../../shared/status-badge/status-badge.component';

// Límite de 10 MB expresado en bytes binarios (alineado con max-file-size=10MB del backend).
const MAX_FILE_BYTES = 10 * 1024 * 1024;
// Frecuencia del polling ligero mientras el lote permanece en estado EN_PROCESO.
const POLLING_MS = 1000;

/**
 * Pantalla de importación masiva JSON (/importaciones), exclusiva de ADMIN.
 * Permite subir un fichero .json (<= 10 MB), seguir el procesamiento asíncrono (202 Accepted)
 * mediante polling cancelable con DestroyRef, consultar el historial de lotes e inspeccionar
 * el detalle de rollback cuando un lote queda en FALLIDO o PARCIAL.
 */
@Component({
  selector: 'app-importaciones',
  standalone: true,
  imports: [
    DatePipe,
    IonButton,
    IonContent,
    IonIcon,
    StateBoxComponent,
    StatusBadgeComponent
  ],
  templateUrl: './importaciones.page.html',
  styleUrl: './importaciones.page.scss'
})
export class ImportacionesPage implements OnInit {
  private readonly importacionesService = inject(ImportacionesService);
  private readonly notificacion = inject(NotificacionService);
  private readonly destroyRef = inject(DestroyRef);

  // Referencia al polling activo para poder cancelarlo al finalizar el lote o salir de la vista.
  private pollingSub: Subscription | null = null;

  // Estado de carga y error del historial (alimenta <app-state-box>).
  readonly cargando = signal(true);
  readonly errorMensaje = signal<string | null>(null);
  readonly errorReintentable = signal(false);

  // Datos de la pantalla: historial, fichero seleccionado, lote en curso y modal/panel de detalle.
  readonly lotes = signal<ImportacionLoteResponseDto[]>([]);
  readonly archivoSeleccionado = signal<File | null>(null);
  readonly errorArchivo = signal<string | null>(null);
  readonly subiendo = signal(false);
  readonly loteActivo = signal<ImportacionLoteResponseDto | null>(null);
  readonly loteDetalle = signal<ImportacionLoteResponseDto | null>(null);

  constructor() {
    // Registro explícito de iconos de Ionic 9 standalone.
    addIcons({
      alertCircleOutline,
      closeOutline,
      cloudUploadOutline,
      documentTextOutline,
      refreshOutline
    });

    // Garantiza que no queden peticiones en segundo plano si el usuario navega a otra vista.
    this.destroyRef.onDestroy(() => this.detenerPolling());
  }

  ngOnInit(): void {
    this.cargarHistorial();
  }

  // Consulta GET /api/v1/importaciones para mostrar el historial actualizado de lotes.
  cargarHistorial(): void {
    this.cargando.set(true);
    this.errorMensaje.set(null);
    this.errorReintentable.set(false);

    this.importacionesService.listarLotes().subscribe({
      next: (lotes) => {
        this.lotes.set(lotes);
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

  // Validación previa en cliente (defensa en profundidad antes de enviar el FormData al servidor).
  alSeleccionarArchivo(event: Event): void {
    this.errorArchivo.set(null);
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;

    if (!file) {
      this.archivoSeleccionado.set(null);
      return;
    }

    if (file.size === 0) {
      this.errorArchivo.set('El archivo seleccionado está vacío.');
      this.archivoSeleccionado.set(null);
      input.value = '';
      return;
    }

    if (!file.name.toLowerCase().endsWith('.json')) {
      this.errorArchivo.set('Solo se permiten archivos con extensión .json.');
      this.archivoSeleccionado.set(null);
      input.value = '';
      return;
    }

    if (file.size > MAX_FILE_BYTES) {
      this.errorArchivo.set('El archivo supera el límite máximo permitido (10 MB).');
      this.archivoSeleccionado.set(null);
      input.value = '';
      return;
    }

    this.archivoSeleccionado.set(file);
  }

  // Envía el fichero al backend sin pasar ejecutadoPor (el servidor resuelve la identidad real).
  iniciarImportacion(inputRef: HTMLInputElement): void {
    const file = this.archivoSeleccionado();
    if (!file || this.subiendo()) {
      return;
    }

    this.subiendo.set(true);
    this.errorArchivo.set(null);

    this.importacionesService.importarVulnerabilidades(file).subscribe({
      next: (lote) => {
        this.subiendo.set(false);
        this.loteActivo.set(lote);
        this.archivoSeleccionado.set(null);
        inputRef.value = '';

        if (lote.estado === 'EN_PROCESO') {
          this.iniciarPolling(lote.id);
        } else {
          this.notificarResultadoLote(lote);
          this.cargarHistorial();
        }
      },
      error: (err) => {
        this.subiendo.set(false);
        const { mensaje } = traducirErrorHttp(err);
        this.errorArchivo.set(mensaje);
        void this.notificacion.error(mensaje);
      }
    });
  }

  abrirDetalle(lote: ImportacionLoteResponseDto): void {
    this.loteDetalle.set(lote);
  }

  cerrarDetalle(): void {
    this.loteDetalle.set(null);
  }

  // Formatea el tamaño del archivo seleccionado en KB o MB para mostrarlo antes de subir.
  formatearTamano(bytes: number): string {
    if (bytes < 1024 * 1024) {
      return `${(bytes / 1024).toFixed(1)} KB`;
    }
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }

  // Consulta periódicamente el estado del lote con switchMap para evitar solapar peticiones.
  private iniciarPolling(loteId: number): void {
    this.detenerPolling();
    this.pollingSub = interval(POLLING_MS)
      .pipe(switchMap(() => this.importacionesService.obtenerLotePorId(loteId)))
      .subscribe({
        next: (lote) => {
          this.loteActivo.set(lote);
          if (lote.estado !== 'EN_PROCESO') {
            this.detenerPolling();
            this.notificarResultadoLote(lote);
            this.cargarHistorial();
          }
        },
        error: (err) => {
          this.detenerPolling();
          const { mensaje } = traducirErrorHttp(err);
          void this.notificacion.error(mensaje);
        }
      });
  }

  private detenerPolling(): void {
    this.pollingSub?.unsubscribe();
    this.pollingSub = null;
  }

  private notificarResultadoLote(lote: ImportacionLoteResponseDto): void {
    if (lote.estado === 'COMPLETADO') {
      void this.notificacion.exito(`Lote #${lote.id} completado (${lote.registrosExito} registros).`);
    } else if (lote.estado === 'PARCIAL') {
      void this.notificacion.aviso(`Lote #${lote.id} finalizado parcialmente (${lote.registrosError} error/es).`);
    } else if (lote.estado === 'FALLIDO') {
      void this.notificacion.error(`Lote #${lote.id} fallido: se aplicó rollback atómico.`);
    }
  }
}
