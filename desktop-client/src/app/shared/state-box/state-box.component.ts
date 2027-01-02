import { Component, input, output } from '@angular/core';
import { IonButton, IonIcon, IonSpinner } from '@ionic/angular';
import { addIcons } from 'ionicons';
import { alertCircleOutline, fileTrayOutline, refreshOutline } from 'ionicons/icons';

/**
 * Bloque reutilizable (shared/) para mostrar los 3 estados típicos de una vista asíncrona:
 * carga (spinner), error (con botón Reintentar opcional según reintentable de http-error.util.ts)
 * y lista vacía.
 */
@Component({
  selector: 'app-state-box',
  standalone: true,
  imports: [IonButton, IonIcon, IonSpinner],
  template: `
    @if (modo() === 'cargando') {
      <div class="vfu-state-box vfu-state-loading" role="status">
        <ion-spinner name="crescent"></ion-spinner>
        <p>{{ mensaje() || 'Cargando datos...' }}</p>
      </div>
    } @else if (modo() === 'error') {
      <div class="vfu-state-box vfu-state-error" role="alert">
        <ion-icon name="alert-circle-outline"></ion-icon>
        <p>{{ mensaje() || 'No se pudo cargar la información.' }}</p>
        @if (reintentable()) {
          <ion-button fill="outline" color="danger" size="small" (click)="reintentar.emit()">
            <ion-icon slot="start" name="refresh-outline"></ion-icon>
            Reintentar
          </ion-button>
        }
      </div>
    } @else {
      <div class="vfu-state-box vfu-state-empty" role="status">
        <ion-icon name="file-tray-outline"></ion-icon>
        <p>{{ mensaje() || 'No hay elementos para mostrar.' }}</p>
      </div>
    }
  `,
  styles: [`
    .vfu-state-box {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 10px;
      padding: 28px 18px;
      border-radius: 10px;
      text-align: center;
      font-size: 0.9rem;
    }

    .vfu-state-box p {
      margin: 0;
    }

    .vfu-state-box ion-icon {
      font-size: 2rem;
    }

    .vfu-state-loading {
      background: var(--vfu-surface);
      border: 1px solid var(--vfu-border-subtle);
      color: var(--vfu-text-secondary);
    }

    .vfu-state-loading ion-spinner {
      color: var(--ion-color-primary);
    }

    .vfu-state-error {
      background: var(--vfu-danger-bg);
      border: 1px solid var(--vfu-danger-border);
      color: var(--vfu-danger-text);
    }

    .vfu-state-empty {
      background: var(--vfu-surface-subtle);
      border: 1px solid var(--vfu-border-subtle);
      color: var(--vfu-text-secondary);
    }
  `]
})
export class StateBoxComponent {
  readonly modo = input.required<'cargando' | 'error' | 'vacio'>();
  readonly mensaje = input<string>();
  readonly reintentable = input(false);
  readonly reintentar = output<void>();

  constructor() {
    addIcons({ alertCircleOutline, fileTrayOutline, refreshOutline });
  }
}
