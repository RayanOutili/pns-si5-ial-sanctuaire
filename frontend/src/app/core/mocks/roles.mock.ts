import { Role } from "../models/roles";

export const roles: Role[] = [
  {
    id: "veterinaire",
    label: "Vétérinaire",
    path: "/veterinaire",
    links: [
      { label: "Suivi clinique", icon: "stethoscope" },
      { label: "Alertes", icon: "bell" },
      { label: "Consultations", icon: "calendarDays" },
      { label: "Seuils d’alerte", icon: "sliders" },
    ],
    user: { initials: "IM", name: "Dr Inès Moreau", title: "Vétérinaire" },
  },
  {
    id: "direction",
    label: "Direction",
    path: "/direction",
    alertCount: 3,
    links: [
      { label: "Vue d’ensemble", icon: "layoutDashboard" },
      { label: "Rapports", icon: "chart" },
      { label: "Équipe & accès", icon: "users" },
    ],
    user: { initials: "RO", name: "Rayan Opus", title: "Direction" },
  },
  {
    id: "soigneur",
    label: "Soigneur animalier",
    path: "/soigneur",
    alertCount: 3,
    links: [
      { label: "Ma journée", icon: "sun" },
      { label: "Mes tâches", icon: "listChecks" },
      { label: "Transmissions", icon: "messages" },
    ],
    user: {
      initials: "CL",
      name: "Camille Laurent",
      title: "Soigneur animalier",
    },
  },
];

export function getRole(id: Role["id"]): Role {
  return roles.find((role) => role.id === id)!;
}
