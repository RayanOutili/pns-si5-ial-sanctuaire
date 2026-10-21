import { Component, Input } from "@angular/core";
import { Role } from "../../models/roles";
import { SidebarComponent } from "../sidebar/sidebar.component";
import { TopbarComponent } from "../topbar/topbar.component";

@Component({
  selector: "app-layout",
  standalone: true,
  imports: [SidebarComponent, TopbarComponent],
  templateUrl: "./layout.component.html",
  styleUrl: "./layout.component.css",
})
export class LayoutComponent {
  @Input({ required: true }) role!: Role;
  @Input({ required: true }) searchPlaceholder = "";
}
