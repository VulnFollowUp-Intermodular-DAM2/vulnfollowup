import { Component, input } from '@angular/core';
import { IonIcon } from '@ionic/angular';
import { addIcons } from 'ionicons';
import { shieldOutline } from 'ionicons/icons';

/**
 * Franja informativa fija y reutilizable (shared/) que indica al usuario el alcance de su rol
 * en la pantalla actual (por ejemplo, modo solo lectura para VIEWER).
 * Utiliza las variables cromáticas --vfu-info-* de variables.scss (contraste WCAG 2.1 AA)
 * y role="status" para accesibilidad con lectores de pantalla.
 */
// 

@Component({
    selector: 'app-role-banner',
    standalone: true,
    imports: [IonIcon],
    template: `
    <div class="vfu-role-banner" role="status">
      <ion-icon [name]="icono()"></ion-icon>
      <span>{{ mensaje() }}</span>
    </div>
  `,
    styles: [`
    .vfu-role-banner {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 10px 14px;
      margin-bottom: 14px;
      border-radius: 8px;
      background-color: var(--vfu-info-bg);
      border: 1px solid var(--vfu-info-border);
      border-left: 4px solid var(--vfu-info-accent);
      color: var(--vfu-info-text);
      font-size: 0.88rem;
      line-height: 1.35;
    }

    ion-icon {
      font-size: 1.15rem;
      flex-shrink: 0;
    }
  `]
})

// Entradas basadas en signals con valores por defecto para que el componente funcione
// tanto sin atributos (<app-role-banner />) como con un mensaje o icono personalizado.

export class RoleBannerComponent {
    readonly mensaje = input('Modo solo lectura: tu perfil actual puede consultar información, pero no realizar modificaciones.');
    readonly icono = input('shield-outline');

    constructor() {
        addIcons({ shieldOutline });
    }
}
