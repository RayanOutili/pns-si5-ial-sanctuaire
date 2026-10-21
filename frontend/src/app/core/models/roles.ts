export type IconName = string;

export type Role = {
  id: "veterinaire" | "direction" | "soigneur";
  label: string;
  path: string;
  alertCount?: number;
  links: { label: string; icon: IconName }[];
  user: { initials: string; name: string; title: string };
};

