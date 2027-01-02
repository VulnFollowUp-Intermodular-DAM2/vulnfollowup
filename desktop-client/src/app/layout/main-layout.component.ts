import { CommonModule } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import {
  IonButton,
  IonButtons,
  IonContent,
  IonFooter,
  IonHeader,
  IonIcon,
  IonItem,
  IonLabel,
  IonList,
  IonListHeader,
  IonMenu,
  IonMenuButton,
  IonMenuToggle,
  IonSplitPane,
  IonTitle,
  IonToolbar
} from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  analyticsOutline,
  barChartOutline,
  bugOutline,
  businessOutline,
  cloudUploadOutline,
  documentTextOutline,
  eyeOutline,
  homeOutline,
  logOutOutline,
  peopleOutline,
  serverOutline,
  shieldCheckmarkOutline,
  shieldOutline,
  warningOutline
} from 'ionicons/icons';
import { AuthService } from '../core/services/auth.service';

@Component({
  selector: 'app-main-layout',
  standalone: true,
  imports: [
    CommonModule,
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    IonSplitPane,
    IonMenu,
    IonHeader,
    IonToolbar,
    IonTitle,
    IonContent,
    IonFooter,
    IonList,
    IonListHeader,
    IonItem,
    IonLabel,
    IonIcon,
    IonButtons,
    IonButton,
    IonMenuButton,
    IonMenuToggle
  ],
  templateUrl: './main-layout.component.html',
  styleUrls: ['./main-layout.component.scss']
})
export class MainLayoutComponent {
  readonly authService = inject(AuthService);

  readonly claseRolBadge = computed(() => {
    switch (this.authService.userRole()) {
      case 'ADMIN':
        return 'vfu-role-badge vfu-role-admin';
      case 'ANALYST':
        return 'vfu-role-badge vfu-role-analyst';
      default:
        return 'vfu-role-badge vfu-role-viewer';
    }
  });

  readonly iconoRol = computed(() => {
    switch (this.authService.userRole()) {
      case 'ADMIN':
        return 'shield-outline';
      case 'ANALYST':
        return 'analytics-outline';
      default:
        return 'eye-outline';
    }
  });

  constructor() {
    addIcons({
      shieldCheckmarkOutline,
      homeOutline,
      logOutOutline,
      serverOutline,
      bugOutline,
      warningOutline,
      businessOutline,
      documentTextOutline,
      cloudUploadOutline,
      barChartOutline,
      peopleOutline,
      shieldOutline,
      analyticsOutline,
      eyeOutline
    });
  }
}
