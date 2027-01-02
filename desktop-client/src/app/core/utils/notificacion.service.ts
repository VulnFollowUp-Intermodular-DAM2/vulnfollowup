import { Injectable, inject } from '@angular/core';
import { AlertController, ToastController } from '@ionic/angular';

type ColorToast = 'success' | 'primary' | 'warning' | 'danger';


// Definimos la clase notificacionService como un servicio inyectable en toda la aplicación, lo que permite su uso en cualquier componente o servicio que lo necesite. 
// El servicio proporciona métodos para mostrar notificaciones de tipo toast y alertas modales, utilizando los controladores de Ionic correspondientes.
@Injectable({ providedIn: 'root' })
export class NotificacionService {
    private readonly toastCtrl = inject(ToastController);
    private readonly alertCtrl = inject(AlertController);


    private async mostrarToast(
        mensaje: string,
        color: ColorToast,
        duracionMs = 3200
    ): Promise<void> {
        const toast = await this.toastCtrl.create({
            message: mensaje,
            color,
            duration: duracionMs,
            position: 'top',
            buttons: [{ text: 'OK', role: 'cancel' }]

        });

        await toast.present();

    }

    exito(mensaje: string, duracionMs?: number): Promise<void> {
        return this.mostrarToast(mensaje, 'success', duracionMs);
    }

    info(mensaje: string, duracionMs = 3200): Promise<void> {
        return this.mostrarToast(mensaje, 'primary', duracionMs);
    }

    aviso(mensaje: string, duracionMs = 3900): Promise<void> {
        return this.mostrarToast(mensaje, 'warning', duracionMs);
    }

    error(mensaje: string, duracionMs = 4500): Promise<void> {
        return this.mostrarToast(mensaje, 'danger', duracionMs);
    }

    /**
     * Dialogo de confirmación antes de realizar una acción crítica, como eliminar un registro.
     * Devuelve true si el usuario pulsa confirmar y false si se cancela. 
     */

    async confirmarAccion(
        titulo: string,
        mensaje: string,
        textoConfirmar = 'Confirmar',
        textoCancelar = 'Cancelar'
    ): Promise<boolean> {
        const alert = await this.alertCtrl.create({
            header: titulo,
            message: mensaje,
            buttons: [
                { text: textoCancelar, role: 'cancel' },
                { text: textoConfirmar, role: 'confirm' }
            ]
        });

        await alert.present();
        const { role } = await alert.onDidDismiss();
        return role === 'confirm';

    }

}

