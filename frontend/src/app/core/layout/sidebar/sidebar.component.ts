import { Component, Input } from "@angular/core";
import { RouterLink, RouterLinkActive } from "@angular/router";
import { IconComponent } from "../../../shared/ui/icon/icon.component";
import { Role } from "../../models/roles";

@Component({
  selector: "app-sidebar",
  standalone: true,
  imports: [IconComponent, RouterLink, RouterLinkActive],
  templateUrl: "./sidebar.component.html",
  styleUrl: "./sidebar.component.css",
})
export class SidebarComponent {
  @Input({ required: true }) role!: Role;
}
