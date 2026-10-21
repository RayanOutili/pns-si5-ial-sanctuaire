import { Component, Input } from "@angular/core";
import { IconComponent } from "../../../shared/ui/icon/icon.component";

@Component({
  selector: "app-topbar",
  standalone: true,
  imports: [IconComponent],
  templateUrl: "./topbar.component.html",
  styleUrl: "./topbar.component.css",
})
export class TopbarComponent {
  @Input({ required: true }) searchPlaceholder = "";
}
