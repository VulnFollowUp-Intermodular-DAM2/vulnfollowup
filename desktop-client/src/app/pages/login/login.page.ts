import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import {
  IonButton,
  IonCard,
  IonCardContent,
  IonCardHeader,
  IonCardSubtitle,
  IonCardTitle,
  IonContent,
  IonIcon,
  IonInput,
  IonItem,
  IonNote,
  IonSpinner
} from '@ionic/angular';
import { addIcons } from 'ionicons';
import { lockClosedOutline, shieldCheckmarkOutline, warningOutline } from 'ionicons/icons';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    IonContent,
    IonCard,
    IonCardHeader,
    IonCardTitle,
    IonCardSubtitle,
    IonCardContent,
    IonItem,
    IonInput,
    IonButton,
    IonNote,
    IonSpinner,
    IonIcon
  ],
  templateUrl: './login.page.html',
  styleUrls: ['./login.page.scss']
})
export class LoginPage {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly apiUrl = environment.apiUrl;
  readonly cargando = signal(false);
  readonly mensajeError = signal<string | null>(null);
  readonly errorTls = signal(false);

  readonly formulario = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]]
  });

  constructor() {
    addIcons({ shieldCheckmarkOutline, lockClosedOutline, warningOutline });

    if (this.authService.isAuthenticated()) {
      void this.router.navigate(['/activos']);
    }
  }

  iniciarSesion(): void {
    if (this.formulario.invalid || this.cargando()) {
      this.formulario.markAllAsTouched();
      return;
    }

    this.cargando.set(true);
    this.mensajeError.set(null);
    this.errorTls.set(false);

    const { email, password } = this.formulario.getRawValue();
    this.authService.login({ email, password }).subscribe({
      next: () => {
        this.cargando.set(false);
        void this.router.navigate(['/activos']);
      },
      error: (err: unknown) => {
        this.cargando.set(false);
        if (err instanceof HttpErrorResponse) {
          if (err.status === 401) {
            this.mensajeError.set('Credenciales incorrectas o cuenta de usuario inactiva.');
            return;
          }
          if (err.status === 400) {
            this.mensajeError.set('Revisa el formato del correo electrónico y la contraseña.');
            return;
          }
          if (err.status === 0) {
            this.errorTls.set(true);
            this.mensajeError.set(
              'No se pudo conectar con la API HTTPS (8443). Comprueba que el backend esté arrancado y acepta el certificado local en el navegador.'
            );
            return;
          }
        }
        this.mensajeError.set('Error inesperado al intentar iniciar sesión.');
      }
    });
  }
}
