import { Component, computed, signal } from '@angular/core';

@Component({
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {
  protected readonly balance = signal(16551);

  protected readonly formattedBalance = computed(() =>
    new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(this.balance())
  );

  protected addMoney(amount: number): void {
    this.balance.update(current => current + amount);
  }
}