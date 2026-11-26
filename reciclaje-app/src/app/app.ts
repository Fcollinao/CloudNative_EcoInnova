import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MsalService } from '@azure/msal-angular';
import type { AccountInfo } from '@azure/msal-browser';
import { finalize, firstValueFrom } from 'rxjs';

import { ECO_INNOVA_SCOPE } from './app.config';

const API_BASE_URL = 'http://localhost:5000/api';
const RABBITMQ_ADMIN_SCOPE =
  'api://a831ba97-cfff-494a-87a6-23a119b6a6c6/RabbitMQ.Admin';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [FormsModule],
  template: `
    <main class="main-container">
      <section class="eco-card" aria-labelledby="titulo">
        <header>
          <span class="badge">Eco-Innova</span>
          <h1 id="titulo">Gestión de reciclaje</h1>
        </header>

        @if (cuentaActiva(); as cuenta) {
          <div class="session-box">
            <span class="status-indicator" aria-hidden="true"></span>
            <div>
              <strong>{{ cuenta.name || cuenta.username }}</strong>
              <p>Sesión iniciada con Microsoft</p>
            </div>
          </div>

          <form class="form-section" (ngSubmit)="enviarEventoRabbitMQ()">
            <h2>Nueva solicitud</h2>

            <div class="form-group">
              <label for="material">Tipo de material</label>
              <select id="material" name="material" [(ngModel)]="solicitud.material">
                <option value="Plástico PET">Plástico PET</option>
                <option value="Cartón / Papel">Cartón / Papel</option>
                <option value="Vidrio">Vidrio</option>
                <option value="Aluminio">Aluminio</option>
              </select>
            </div>

            <div class="form-group">
              <label for="peso">Peso (kg)</label>
              <input
                id="peso"
                name="pesoKilos"
                type="number"
                min="0.01"
                step="any"
                required
                [(ngModel)]="solicitud.pesoKilos"
              >
            </div>

            <button type="submit" class="btn btn-primary btn-full" [disabled]="ocupado()">
              {{ ocupado() ? 'Procesando…' : 'Registrar solicitud' }}
            </button>
          </form>

          <div class="button-group">
            <button type="button" class="btn btn-secondary"
                    [disabled]="ocupado()" (click)="probarBackend()">
              Probar conexión con la API
            </button>
            <button type="button" class="btn btn-secondary"
                    [disabled]="ocupado()" (click)="logout()">
              Cerrar sesión
            </button>
          </div>

          <details class="admin-section">
            <summary>Prueba de administración de RabbitMQ</summary>
            <div class="button-group">
              <button type="button" class="btn btn-secondary"
                      [disabled]="ocupado()" (click)="probarAdminRabbitMQ('crear')">
                Crear recursos EP5
              </button>
              <button type="button" class="btn btn-secondary"
                      [disabled]="ocupado()" (click)="probarAdminRabbitMQ('eliminar')">
                Eliminar recursos EP5
              </button>
            </div>
          </details>

          <details class="admin-section">
            <summary>Prueba de administración de Kafka</summary>
            <p>Topic de prueba: <code>ecoinnova.admin.prueba</code></p>
            <div class="button-group">
              <button type="button" class="btn btn-secondary"
                      [disabled]="ocupado()" (click)="probarAdminKafka('POST')">
                Crear topic
              </button>
              <button type="button" class="btn btn-secondary"
                      [disabled]="ocupado()" (click)="probarAdminKafka('PATCH')">
                Cambiar retención a 2 días
              </button>
              <button type="button" class="btn btn-secondary"
                      [disabled]="ocupado()" (click)="probarAdminKafka('DELETE')">
                Eliminar topic de prueba
              </button>
            </div>
          </details>

        } @else {
          <p class="subtitle">
            Accede con tu cuenta institucional para registrar solicitudes de reciclaje.
          </p>
          <button type="button" class="btn btn-primary"
                  [disabled]="ocupado()" (click)="iniciarSesion()">
            {{ ocupado() ? 'Conectando…' : 'Iniciar sesión con Microsoft' }}
          </button>
        }

        @if (respuesta()) {
          <div class="response-card" role="status">
            {{ respuesta() }}
          </div>
        }
      </section>
    </main>
  `,
  styles: [`
    :host {
      display: block;
      color: #173b30;
      font-family: 'Segoe UI', system-ui, sans-serif;
    }

    .main-container {
      min-height: 100vh;
      box-sizing: border-box;
      display: grid;
      place-items: center;
      padding: 24px;
      background: linear-gradient(135deg, #edf7ef, #cde6d3);
    }

    .eco-card {
      width: min(100%, 600px);
      box-sizing: border-box;
      padding: clamp(24px, 6vw, 42px);
      background: white;
      border-radius: 20px;
      box-shadow: 0 12px 40px #173b301a;
    }

    .badge {
      display: inline-block;
      padding: 6px 12px;
      border-radius: 20px;
      background: #e1f1e5;
      color: #214e3c;
      font-size: 0.85rem;
      font-weight: 700;
    }

    h1 {
      margin: 12px 0 20px;
      font-size: clamp(1.7rem, 5vw, 2.2rem);
    }

    h2 {
      margin: 0 0 18px;
      font-size: 1.2rem;
    }

    .subtitle {
      margin: 0 0 20px;
      color: #495d54;
    }

    .session-box {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 12px 16px;
      margin-bottom: 20px;
      border-radius: 12px;
      background: #edf7ef;
      overflow-wrap: anywhere;
    }

    .session-box p {
      margin: 3px 0 0;
      font-size: 0.9rem;
      color: #495d54;
    }

    .status-indicator {
      flex: 0 0 10px;
      height: 10px;
      border-radius: 50%;
      background: #367c55;
    }

    .form-section {
      padding: 20px;
      border: 1px solid #d8e5db;
      border-radius: 14px;
    }

    .form-group {
      margin-bottom: 16px;
    }

    label {
      display: block;
      margin-bottom: 6px;
      font-weight: 600;
    }

    input, select {
      box-sizing: border-box;
      width: 100%;
      padding: 10px 12px;
      border: 1px solid #a8bbb0;
      border-radius: 8px;
      background: white;
      color: inherit;
      font: inherit;
    }

    .button-group {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      margin-top: 16px;
    }

    .admin-section {
      margin-top: 18px;
      padding-top: 14px;
      border-top: 1px solid #d8e5db;
    }

    summary {
      cursor: pointer;
      font-weight: 600;
    }

    .btn {
      padding: 11px 16px;
      border: 1px solid transparent;
      border-radius: 8px;
      font: inherit;
      font-weight: 600;
      cursor: pointer;
    }

    .btn-primary {
      background: #21543f;
      color: white;
    }

    .btn-primary:hover:enabled {
      background: #173e2f;
    }

    .btn-secondary {
      border-color: #9cb5a6;
      background: white;
      color: #21543f;
    }

    .btn-secondary:hover:enabled {
      background: #edf7ef;
    }

    .btn-full {
      width: 100%;
    }

    .btn:disabled {
      opacity: 0.65;
      cursor: wait;
    }

    :is(button, input, select, summary):focus-visible {
      outline: 2px solid #367c55;
      outline-offset: 3px;
    }

    .response-card {
      margin-top: 18px;
      padding: 12px 16px;
      border-left: 4px solid #367c55;
      border-radius: 8px;
      background: #edf7ef;
      overflow-wrap: anywhere;
    }
  `]
})
export class AppComponent {
  readonly cuentaActiva = signal<AccountInfo | null>(null);
  readonly ocupado = signal(false);
  readonly respuesta = signal('');

  solicitud: { material: string; pesoKilos: number | null } = {
    material: 'Plástico PET',
    pesoKilos: 2
  };

  constructor(
    private readonly authService: MsalService,
    private readonly http: HttpClient
  ) {
    this.cuentaActiva.set(this.authService.instance.getActiveAccount());
  }

  async iniciarSesion(): Promise<void> {
    if (this.ocupado()) return;

    this.ocupado.set(true);
    this.respuesta.set('');

    try {
      const resultado = await this.authService.instance.loginPopup({
        scopes: [ECO_INNOVA_SCOPE],
        prompt: 'select_account'
      });

      this.authService.instance.setActiveAccount(resultado.account);
      this.cuentaActiva.set(resultado.account);
    } catch (error) {
      console.error('Error al iniciar sesión con Microsoft', error);
      this.respuesta.set('No se pudo iniciar sesión con Microsoft.');
    } finally {
      this.ocupado.set(false);
    }
  }

  async enviarEventoRabbitMQ(): Promise<void> {
    const cuenta = this.cuentaActiva();
    if (!cuenta || this.ocupado()) return;

    const { material, pesoKilos } = this.solicitud;
    if (pesoKilos === null || !Number.isFinite(pesoKilos) || pesoKilos <= 0) {
      this.respuesta.set('Ingresa un peso mayor que cero.');
      return;
    }

    this.ocupado.set(true);
    this.respuesta.set('');

    try {
      const resultado = await this.authService.instance.acquireTokenSilent({
        account: cuenta,
        scopes: [ECO_INNOVA_SCOPE]
      });

      if (!resultado.accessToken) {
        this.respuesta.set('Microsoft no devolvió un token de acceso para Eco-Innova.');
        return;
      }

      const { solicitudId } = await firstValueFrom(
        this.http.post<{ solicitudId: string }>(
          `${API_BASE_URL}/solicitudes`,
          { material, pesoKilos },
          { headers: { Authorization: `Bearer ${resultado.accessToken}` } }
        )
      );

      this.respuesta.set(`Solicitud aceptada: ${solicitudId}`);
    } catch (error) {
      this.respuesta.set(
        error instanceof HttpErrorResponse
          ? this.mensajeError(error.status)
          : 'Microsoft no pudo obtener el permiso para la API. Vuelve a iniciar sesión.'
      );
    } finally {
      this.ocupado.set(false);
    }
  }

  probarBackend(): void {
    if (!this.cuentaActiva() || this.ocupado()) return;

    this.ocupado.set(true);
    this.respuesta.set('');

    this.http.get(`${API_BASE_URL}/puntos`, {
      responseType: 'text'
    }).pipe(
      finalize(() => this.ocupado.set(false))
    ).subscribe({
      next: (resultado) => this.respuesta.set(resultado),
      error: (error) => this.respuesta.set(this.mensajeError(error.status))
    });
  }

  async probarAdminRabbitMQ(accion: 'crear' | 'eliminar'): Promise<void> {
    const cuenta = this.cuentaActiva();
    if (!cuenta || this.ocupado()) return;

    this.ocupado.set(true);
    this.respuesta.set('');

    const baseUrl = `${API_BASE_URL}/admin`;
    const queue = 'demo.ep5.queue';
    const exchange = 'demo.ep5.exchange';
    const binding = { queue, exchange, routingKey: 'demo.ep5.prueba' };
    let paso = 'obtener el permiso RabbitMQ.Admin';

    try {
      const resultado = await this.authService.instance.acquireTokenSilent({
        account: cuenta,
        scopes: [RABBITMQ_ADMIN_SCOPE]
      });

      if (!resultado.accessToken) {
        this.respuesta.set('Microsoft no devolvió un token de administración.');
        return;
      }

      const opciones = {
        headers: { Authorization: `Bearer ${resultado.accessToken}` },
        responseType: 'text' as const
      };

      if (accion === 'crear') {
        paso = 'crear la cola';
        await firstValueFrom(this.http.post(
          `${baseUrl}/queues`, { name: queue, durable: true }, opciones
        ));

        paso = 'crear el exchange';
        await firstValueFrom(this.http.post(
          `${baseUrl}/exchanges`,
          { name: exchange, type: 'direct', durable: true },
          opciones
        ));

        paso = 'crear el binding';
        await firstValueFrom(this.http.post(
          `${baseUrl}/bindings`, binding, opciones
        ));

        this.respuesta.set('EP5: cola, exchange y binding creados.');
        return;
      }

      paso = 'eliminar el binding';
      await firstValueFrom(this.http.delete(`${baseUrl}/bindings`, {
        ...opciones,
        body: binding
      }));

      paso = 'eliminar la cola';
      await firstValueFrom(this.http.delete(`${baseUrl}/queues/${queue}`, opciones));

      paso = 'eliminar el exchange';
      await firstValueFrom(this.http.delete(`${baseUrl}/exchanges/${exchange}`, opciones));

      this.respuesta.set('EP5: binding, cola y exchange eliminados.');
    } catch (error) {
      const detalle = error instanceof HttpErrorResponse
        ? this.mensajeError(error.status)
        : 'Cierra sesión, vuelve a entrar y repite la prueba.';
      this.respuesta.set(`Falló el paso «${paso}». ${detalle}`);
    } finally {
      this.ocupado.set(false);
    }
  }

  async probarAdminKafka(metodo: 'POST' | 'PATCH' | 'DELETE'): Promise<void> {
    const cuenta = this.cuentaActiva();
    if (!cuenta || this.ocupado()) return;

    this.ocupado.set(true);
    this.respuesta.set('');

    try {
      const resultado = await this.authService.instance.acquireTokenSilent({
        account: cuenta,
        scopes: [RABBITMQ_ADMIN_SCOPE]
      });

      if (!resultado.accessToken) {
        this.respuesta.set('Microsoft no devolvió un token de administración.');
        return;
      }

      const url = `${API_BASE_URL}/admin/kafka/topics/prueba`;
      const respuesta = await firstValueFrom(this.http.request(metodo, url, {
        headers: { Authorization: `Bearer ${resultado.accessToken}` },
        observe: 'response',
        responseType: 'text'
      }));

      const mensajes = {
        POST: 'Topic creado con retención de 1 día.',
        PATCH: 'Retención actualizada a 2 días.',
        DELETE: 'Topic de prueba eliminado.'
      };
      this.respuesta.set(`Kafka (HTTP ${respuesta.status}): ${mensajes[metodo]}`);
    } catch (error) {
      const detalle = error instanceof HttpErrorResponse
        ? this.mensajeError(error.status)
        : 'No se pudo obtener el permiso de administración de Microsoft.';
      this.respuesta.set(`Kafka: ${detalle}`);
    } finally {
      this.ocupado.set(false);
    }
  }


  async logout(): Promise<void> {
    const cuenta = this.cuentaActiva();
    if (!cuenta || this.ocupado()) return;

    this.ocupado.set(true);

    try {
      await this.authService.instance.logoutRedirect({
        account: cuenta,
        postLogoutRedirectUri: 'http://localhost:4200'
      });
    } catch (error) {
      console.error('Error al cerrar sesión con Microsoft', error);
      this.respuesta.set('No se pudo cerrar la sesión.');
    } finally {
      this.ocupado.set(false);
    }
  }

  private mensajeError(estado?: number): string {
    if (estado === 0) return 'No se pudo conectar con la API.';
    if (estado === 401) return 'La API rechazó la autenticación (HTTP 401).';
    if (estado === 403) return 'La cuenta no tiene autorización para esta operación (HTTP 403).';
    if (estado) return `La API rechazó la solicitud (HTTP ${estado}).`;
    return 'No se pudo autorizar la petición con Microsoft.';
  }
}

