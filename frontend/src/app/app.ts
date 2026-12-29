import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { mensajeDeError } from './mensaje-de-error';

@Component({
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly http = inject(HttpClient);

  protected readonly cerrando = signal(false);
  protected readonly cerrado = signal(false);
  protected readonly error = signal('');

  /** Apaga el sistema, que antes termina lo que esté guardando (RNF-04). */
  protected async salir(): Promise<void> {
    this.cerrando.set(true);
    this.error.set('');
    try {
      await firstValueFrom(this.http.post('/api/salir', {}));
      this.cerrado.set(true);
    } catch (error) {
      this.error.set(mensajeDeError(error));
    } finally {
      this.cerrando.set(false);
    }
  }
}
