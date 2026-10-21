import { Component, Input } from '@angular/core';
import { IconComponent } from '../../../../shared/ui/icon/icon.component';
import type { AlertView } from '../../../../core/models/monitoring.models';
import type { AnimalView } from '../../../../core/models/registry.models';

@Component({ selector: 'app-veterinaire-signals', standalone: true, imports: [IconComponent], templateUrl: './veterinaire-signals.component.html', styleUrl: './veterinaire-signals.component.css' })
export class VeterinaireSignalsComponent {
	@Input({ required: true }) alerts: AlertView[] = [];
	@Input() animal: AnimalView | null = null;
}
