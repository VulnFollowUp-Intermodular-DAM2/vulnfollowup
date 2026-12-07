import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import {
  AlertController,
  IonButton,
  IonButtons,
  IonCard,
  IonCardContent,
  IonContent,
  IonHeader,
  IonIcon,
  IonInput,
  IonItem,
  IonModal,
  IonNote,
  IonSearchbar,
  IonSelect,
  IonSelectOption,
  IonSpinner,
  IonTitle,
  IonToggle,
  IonToolbar,
  ToastController
} from '@ionic/angular';
import { addIcons } from 'ionicons';
import {
  addOutline,
  alertCircleOutline,
  checkmarkCircleOutline,
  closeOutline,
  createOutline,
  informationCircleOutline,
  refreshOutline,
  serverOutline,
  trashOutline,
  warningOutline
} from 'ionicons/icons';
import { catchError, forkJoin, of } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { ActivoDto, ContratoResponseDto, Criticidad, ProveedorDto, TipoActivo } from '../../models';
import { ActivosService, ContratosService, ProveedoresService } from '../../services';

const IPV4_REGEX =
  /^(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)(\.(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)){3}$/;

/**
 * Valida que el campo opcional contenga una dirección IPv4 o IPv6 sintácticamente válida.
 */
function validadorDireccionIp(control: AbstractControl): ValidationErrors | null {
  const raw = typeof control.value === 'string' ? control.value.trim() : '';
  if (!raw) {
    return null;
  }
  if (IPV4_REGEX.test(raw)) {
    return null;
  }
  if (raw.includes(':')) {
    try {
      new URL(`http://[${raw}]`);
      return null;
    } catch {
      return { ipInvalida: true };
    }
  }
  return { ipInvalida: true };
}

@Component({
  selector: 'app-activos',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    IonContent,
    IonCard,
    IonCardContent,
    IonButton,
    IonButtons,
    IonIcon,
    IonSearchbar,
    IonSelect,
    IonSelectOption,
    IonToggle,
    IonSpinner,
    IonModal,
    IonHeader,
    IonToolbar,
    IonTitle,
    IonItem,
    IonInput,
    IonNote
  ],
  templateUrl: './activos.page.html',
  styleUrls: ['./activos.page.scss']
})
export class ActivosPage implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly activosService = inject(ActivosService);
  private readonly proveedoresService = inject(ProveedoresService);
  private readonly contratosService = inject(ContratosService);
  private readonly alertCtrl = inject(AlertController);
  private readonly toastCtrl = inject(ToastController);
  readonly authService = inject(AuthService);

  readonly tiposActivo: readonly TipoActivo[] = [
    'SERVIDOR',
    'ESTACION_TRABAJO',
    'DISPOSITIVO_RED',
    'BASE_DATOS',
    'APLICACION_WEB',
    'SERVICIO_CLOUD',
    'OTRO'
  ];

  readonly criticidades: readonly Criticidad[] = ['CRITICA', 'ALTA', 'MEDIA', 'BAJA'];

  // Estado reactivo de datos y filtros
  readonly activos = signal<ActivoDto[]>([]);
  readonly proveedores = signal<ProveedorDto[]>([]);
  readonly contratos = signal<ContratoResponseDto[]>([]);
  readonly criticidadFiltro = signal<string>('TODAS');
  readonly terminoBusqueda = signal<string>('');
  readonly mostrarInactivos = signal<boolean>(true);
  readonly cargando = signal<boolean>(false);
  readonly mensajeError = signal<string | null>(null);
  readonly avisoCatalogos = signal<string | null>(null);
  readonly desactivandoId = signal<number | null>(null);

  // Estado del modal de alta / edición
  readonly modalAbierto = signal<boolean>(false);
  readonly activoEditando = signal<ActivoDto | null>(null);
  readonly guardando = signal<boolean>(false);
  readonly errorModal = signal<string | null>(null);
  readonly proveedorSeleccionadoModal = signal<number | null>(null);

  // Indicadores de filtros activos
  readonly hayFiltroCriticidad = computed(() => this.criticidadFiltro() !== 'TODAS');
  readonly hayFiltrosActivos = computed(
    () =>
      this.hayFiltroCriticidad() ||
      this.terminoBusqueda().trim().length > 0 ||
      !this.mostrarInactivos()
  );

  // Métricas KPI calculadas sobre los datos cargados desde servidor
  readonly totalActivos = computed(() => this.activos().length);
  readonly activosCriticos = computed(
    () => this.activos().filter((a) => (a.criticidad ?? '').toUpperCase() === 'CRITICA').length
  );
  readonly activosOperativos = computed(() => this.activos().filter((a) => a.activo !== false).length);
  readonly activosInactivos = computed(() => this.activos().filter((a) => a.activo === false).length);

  // Listado filtrado en memoria (búsqueda por texto + estado activo)
  readonly activosFiltrados = computed(() => {
    const texto = this.terminoBusqueda().trim().toLowerCase();
    const verInactivos = this.mostrarInactivos();

    return this.activos().filter((a) => {
      if (!verInactivos && a.activo === false) {
        return false;
      }
      if (!texto) {
        return true;
      }
      const campos = [
        a.nombre,
        a.codigoInventario ?? '',
        a.tipoActivo,
        a.direccionIp ?? '',
        a.fqdn ?? '',
        a.ubicacion ?? ''
      ];
      return campos.some((c) => c.toLowerCase().includes(texto));
    });
  });

  // Contratos filtrados según el proveedor elegido en el formulario (coherencia V002)
  readonly contratosDisponibles = computed(() => {
    const provId = this.proveedorSeleccionadoModal();
    if (provId == null) {
      return this.contratos();
    }
    return this.contratos().filter((c) => c.proveedorId === provId);
  });

  readonly formulario = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(100)]],
    codigoInventario: ['', [Validators.maxLength(50)]],
    tipoActivo: ['SERVIDOR' as string, [Validators.required, Validators.maxLength(30)]],
    direccionIp: ['', [Validators.maxLength(45), validadorDireccionIp]],
    fqdn: ['', [Validators.maxLength(255)]],
    ubicacion: ['', [Validators.maxLength(100)]],
    criticidad: ['MEDIA' as string, [Validators.required]],
    proveedorId: [null as number | null],
    contratoId: [null as number | null],
    activo: [true]
  });

  constructor() {
    addIcons({
      addOutline,
      createOutline,
      trashOutline,
      refreshOutline,
      serverOutline,
      alertCircleOutline,
      checkmarkCircleOutline,
      informationCircleOutline,
      warningOutline,
      closeOutline
    });
  }

  ngOnInit(): void {
    this.cargarCatalogosAuxiliares();
    this.cargarActivos();
  }

  cargarActivos(): void {
    this.cargando.set(true);
    this.mensajeError.set(null);

    const criticidad = this.criticidadFiltro();
    this.activosService.listar(criticidad).subscribe({
      next: (lista) => {
        this.activos.set(lista);
        this.cargando.set(false);
      },
      error: (err: unknown) => {
        this.cargando.set(false);
        this.mensajeError.set(this.extraerMensajeError(err, 'No se pudo cargar el inventario de activos.'));
      }
    });
  }

  recargarCatalogos(): void {
    this.cargarCatalogosAuxiliares();
  }

  onCambiarCriticidad(valor: unknown): void {
    const normalizada = typeof valor === 'string' && valor.trim() ? valor.trim().toUpperCase() : 'TODAS';
    if (normalizada === this.criticidadFiltro()) {
      return;
    }
    this.criticidadFiltro.set(normalizada);
    this.cargarActivos();
  }

  onBuscar(valor: string | null | undefined): void {
    this.terminoBusqueda.set(valor ?? '');
  }

  limpiarFiltros(): void {
    const requiereRecarga = this.criticidadFiltro() !== 'TODAS';
    this.criticidadFiltro.set('TODAS');
    this.terminoBusqueda.set('');
    this.mostrarInactivos.set(true);
    if (requiereRecarga) {
      this.cargarActivos();
    }
  }

  abrirModalCrear(): void {
    if (!this.authService.canManageActivos()) {
      return;
    }
    this.activoEditando.set(null);
    this.errorModal.set(null);
    this.proveedorSeleccionadoModal.set(null);
    this.formulario.reset({
      nombre: '',
      codigoInventario: '',
      tipoActivo: 'SERVIDOR',
      direccionIp: '',
      fqdn: '',
      ubicacion: '',
      criticidad: 'MEDIA',
      proveedorId: null,
      contratoId: null,
      activo: true
    });
    this.modalAbierto.set(true);
  }

  abrirModalEditar(activo: ActivoDto): void {
    if (!this.authService.canEditActivos()) {
      return;
    }
    this.activoEditando.set(activo);
    this.errorModal.set(null);
    this.proveedorSeleccionadoModal.set(activo.proveedorId ?? null);
    this.formulario.reset({
      nombre: activo.nombre,
      codigoInventario: activo.codigoInventario ?? '',
      tipoActivo: activo.tipoActivo || 'SERVIDOR',
      direccionIp: activo.direccionIp ?? '',
      fqdn: activo.fqdn ?? '',
      ubicacion: activo.ubicacion ?? '',
      criticidad: activo.criticidad ?? 'MEDIA',
      proveedorId: activo.proveedorId ?? null,
      contratoId: activo.contratoId ?? null,
      activo: activo.activo !== false
    });
    this.modalAbierto.set(true);
  }

  cerrarModal(): void {
    this.modalAbierto.set(false);
    this.activoEditando.set(null);
    this.errorModal.set(null);
  }

  onCambioProveedorModal(valor: unknown): void {
    const provId = typeof valor === 'number' ? valor : null;
    this.proveedorSeleccionadoModal.set(provId);

    const contratoActualId = this.formulario.controls.contratoId.value;
    if (provId != null && contratoActualId != null) {
      const contrato = this.contratos().find((c) => c.id === contratoActualId);
      if (contrato && contrato.proveedorId !== provId) {
        this.formulario.controls.contratoId.setValue(null);
      }
    }
  }

  onCambioContratoModal(valor: unknown): void {
    const contratoId = typeof valor === 'number' ? valor : null;
    if (contratoId == null) {
      return;
    }
    const contrato = this.contratos().find((c) => c.id === contratoId);
    if (contrato && this.formulario.controls.proveedorId.value !== contrato.proveedorId) {
      this.formulario.controls.proveedorId.setValue(contrato.proveedorId);
      this.proveedorSeleccionadoModal.set(contrato.proveedorId);
    }
  }

  guardarActivo(): void {
    const editando = this.activoEditando();
    const esEdicion = editando?.id != null;
    const tienePermiso = esEdicion
      ? this.authService.canEditActivos()
      : this.authService.canManageActivos();

    if (!tienePermiso || this.guardando()) {
      return;
    }
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const raw = this.formulario.getRawValue();
    const payload: ActivoDto = {
      id: editando?.id ?? null,
      nombre: raw.nombre.trim(),
      codigoInventario: this.limpiarOpcional(raw.codigoInventario),
      tipoActivo: raw.tipoActivo,
      direccionIp: this.limpiarOpcional(raw.direccionIp),
      fqdn: this.limpiarOpcional(raw.fqdn),
      ubicacion: this.limpiarOpcional(raw.ubicacion),
      criticidad: raw.criticidad,
      responsableId: editando?.responsableId ?? null,
      proveedorId: raw.proveedorId,
      contratoId: raw.contratoId,
      activo: raw.activo
    };

    this.guardando.set(true);
    this.errorModal.set(null);

    const peticion$ =
      editando?.id != null
        ? this.activosService.actualizar(editando.id, payload)
        : this.activosService.crear(payload);

    peticion$.subscribe({
      next: () => {
        this.guardando.set(false);
        this.cerrarModal();
        this.cargarActivos();
        void this.mostrarToast(
          editando ? 'Activo actualizado correctamente.' : 'Activo registrado correctamente.',
          'success'
        );
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(this.extraerMensajeError(err, 'Error al guardar el activo.'));
      }
    });
  }

  async confirmarDesactivacion(activo: ActivoDto): Promise<void> {
    if (!this.authService.canManageActivos() || activo.id == null || this.desactivandoId() !== null) {
      return;
    }

    const alerta = await this.alertCtrl.create({
      header: 'Confirmar baja lógica',
      message: `¿Desactivar el activo "${activo.nombre}"? Se conservará su historial de hallazgos y auditoría (activo = false).`,
      buttons: [
        { text: 'Cancelar', role: 'cancel' },
        {
          text: 'Desactivar',
          role: 'destructive',
          handler: () => {
            this.ejecutarDesactivacion(activo.id!);
          }
        }
      ]
    });
    await alerta.present();
  }

  nombreProveedor(proveedorId?: number | null): string {
    if (proveedorId == null) {
      return '—';
    }
    return this.proveedores().find((p) => p.id === proveedorId)?.nombre ?? `Proveedor #${proveedorId}`;
  }

  codigoContrato(contratoId?: number | null): string {
    if (contratoId == null) {
      return '';
    }
    return (
      this.contratos().find((c) => c.id === contratoId)?.codigoReferencia ?? `Contrato #${contratoId}`
    );
  }

  claseCriticidad(criticidad?: string | null): string {
    switch ((criticidad ?? '').toUpperCase()) {
      case 'CRITICA':
        return 'vfu-badge vfu-sev-critica';
      case 'ALTA':
        return 'vfu-badge vfu-sev-alta';
      case 'MEDIA':
        return 'vfu-badge vfu-sev-media';
      case 'BAJA':
        return 'vfu-badge vfu-sev-baja';
      default:
        return 'vfu-badge vfu-sev-informativa';
    }
  }

  private ejecutarDesactivacion(id: number): void {
    if (!this.authService.canManageActivos() || this.desactivandoId() !== null) {
      return;
    }
    this.desactivandoId.set(id);

    this.activosService.desactivar(id).subscribe({
      next: () => {
        this.desactivandoId.set(null);
        this.cargarActivos();
        void this.mostrarToast('Activo desactivado lógicamente (204 No Content).', 'medium');
      },
      error: (err: unknown) => {
        this.desactivandoId.set(null);
        void this.mostrarToast(
          this.extraerMensajeError(err, 'No se pudo desactivar el activo.'),
          'danger'
        );
      }
    });
  }

  private cargarCatalogosAuxiliares(): void {
    let falloProveedores = false;
    let falloContratos = false;

    forkJoin({
      proveedores: this.proveedoresService.listar().pipe(
        catchError(() => {
          falloProveedores = true;
          return of([] as ProveedorDto[]);
        })
      ),
      contratos: this.contratosService.listar().pipe(
        catchError(() => {
          falloContratos = true;
          return of([] as ContratoResponseDto[]);
        })
      )
    }).subscribe(({ proveedores, contratos }) => {
      this.proveedores.set(proveedores);
      this.contratos.set(contratos);

      if (falloProveedores || falloContratos) {
        const afectados = [
          falloProveedores ? 'proveedores TIC' : null,
          falloContratos ? 'contratos DORA' : null
        ]
          .filter(Boolean)
          .join(' y ');
        this.avisoCatalogos.set(
          `No se pudieron cargar los catálogos auxiliares (${afectados}). Se mostrarán los IDs numéricos hasta que se restablezca la conexión.`
        );
      } else {
        this.avisoCatalogos.set(null);
      }
    });
  }

  private limpiarOpcional(valor: string): string | null {
    const limpio = valor.trim();
    return limpio.length > 0 ? limpio : null;
  }

  private async mostrarToast(message: string, color: string): Promise<void> {
    const toast = await this.toastCtrl.create({
      message,
      duration: 2800,
      position: 'bottom',
      color
    });
    await toast.present();
  }

  private extraerMensajeError(err: unknown, fallback: string): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 0) {
        return 'Sin conexión con la API HTTPS (8443). Verifica el servidor y el certificado local.';
      }
      if (err.status === 403) {
        return 'Operación denegada (403 Forbidden): tu rol no tiene permisos suficientes.';
      }
      if (err.status === 409) {
        return err.error?.message ?? 'Conflicto de unicidad (409): código de inventario duplicado.';
      }
      if (typeof err.error?.message === 'string' && err.error.message.trim().length > 0) {
        return err.error.message;
      }
      return `${fallback} (HTTP ${err.status})`;
    }
    return fallback;
  }
}
