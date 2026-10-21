export type HabitatMock = {
  code: string;
  name: string;
  status: string;
  image: string;
  summary: string;
  health: { label: string; tone: string };
  condition: { label: string; tone: string };
  next: string;
};
export type TaskMock = {
  time: string;
  title: string;
  meta: string;
  priority: boolean;
  completed?: boolean;
};

export const habitats: HabitatMock[] = [
  {
    code: "B03",
    name: "Bambouseraie",
    status: "En danger · EN",
    image:
      "https://api.builder.io/api/v1/image/assets/TEMP/7f6a4e086d0986f1c4039e99bb19f797052b7c32?width=747",
    summary: "3 pandas roux · Nala, Tao, Luma",
    health: { label: "Nala · température élevée", tone: "danger" },
    condition: { label: "Humidité 82 % · à corriger", tone: "warning" },
    next: "Observation de Nala à 09:45",
  },
  {
    code: "A01",
    name: "Clairière des tortues",
    status: "En danger critique · CR",
    image:
      "https://api.builder.io/api/v1/image/assets/TEMP/a6f70a0e69f35d2e24742e2f6903ac9731b86a2b?width=747",
    summary: "4 tortues radiées · dont Milo",
    health: { label: "4 animaux stables", tone: "success" },
    condition: { label: "Enclos conforme · 26 °C", tone: "success" },
    next: "Nourrissage prévu à 10:00",
  },
  {
    code: "V02",
    name: "Volière des aras",
    status: "En danger critique · CR",
    image:
      "https://api.builder.io/api/v1/image/assets/TEMP/2fd2d29b3a35e15d6acaa352f4328d17296f185b?width=747",
    summary: "4 aras de Buffon · dont Rio",
    health: { label: "4 animaux stables", tone: "success" },
    condition: { label: "Grillage à réparer", tone: "warning" },
    next: "Entretien prévu à 10:30",
  },
];

export const tasks: TaskMock[] = [
  {
    time: "09:45",
    title: "Observer la respiration de Nala",
    meta: "Observation · B03",
    priority: true,
  },
  {
    time: "10:00",
    title: "Distribuer la ration végétale",
    meta: "Nourrissage · A01",
    priority: false,
  },
  {
    time: "10:15",
    title: "Aérer et contrôler l’humidité",
    meta: "Entretien · B03",
    priority: false,
  },
  {
    time: "10:30",
    title: "Sécuriser le grillage de la volière",
    meta: "Entretien · V02",
    priority: false,
  },
];
