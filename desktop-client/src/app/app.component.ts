import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import {
  IonApp,
  IonButton,
  IonButtons,
  IonChip,
  IonHeader,
  IonIcon,
  IonLabel,
  IonRouterOutlet,
  IonTitle,
  IonToolbar
} from '@ionic/angular';
import { addIcons } from 'ionicons';
import { logOutOutline, shieldCheckmarkOutline } from 'ionicons/icons';
import { AuthService } from './core/services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    CommonModule,
    IonApp,
    IonHeader,
    IonToolbar,
    IonTitle,
    IonButtons,
    IonButton,
    IonChip,
    IonIcon,
    IonLabel,
    IonRouterOutlet
  ],
  template: `
    <ion-app>
      @if (authService.isAuthenticated()) {
        <ion-header>
          <ion-toolbar>
            <ion-title>
              <div class="vfu-brand">
                <ion-icon name="shield-checkmark-outline"></ion-icon>
                <span>VulnFollowUp</span>
              </div>
            </ion-title>
            <ion-buttons slot="end" class="vfu-toolbar-actions">
              <ion-chip [color]="rolColor(authService.userRole())" class="vfu-role-chip">
                <ion-label>
                  {{ authService.currentUser()?.nombreUsuario }} · {{ authService.userRole() }}
                </ion-label>
              </ion-chip>
              <ion-button (click)="authService.logout()" aria-label="Cerrar sesión">
                <ion-icon slot="start" name="log-out-outline"></ion-icon>
                Salir
              </ion-button>
            </ion-buttons>
          </ion-toolbar>
        </ion-header>
      }
      <ion-router-outlet></ion-router-outlet>
    </ion-app>
  `,
  styles: [
    `
      .vfu-brand {
        display: flex;
        align-items: center;
        gap: 8px;
        font-weight: 600;
        font-size: 1rem;
      }

      .vfu-toolbar-actions {
        display: flex;
        align-items: center;
        gap: 6px;
        padding-right: 8px;
      }

      .vfu-role-chip {
        --background: rgba(255, 255, 255, 0.14);
        --color: #ffffff;
        font-weight: 600;
        font-size: 0.78rem;
      }
    `
  ]
})
export class AppComponent {
  readonly authService = inject(AuthService);

  constructor() {
    addIcons({ shieldCheckmarkOutline, logOutOutline });
  }

  rolColor(rol: string): string {
    switch (rol.toUpperCase()) {
      case 'ADMIN':
        return 'danger';
      case 'ANALYST':
        return 'primary';
      default:
        return 'medium';
    }
  }
}
