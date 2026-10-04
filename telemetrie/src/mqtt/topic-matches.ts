// Indique si un topic correspond à un filtre MQTT (jokers + et #).
// Le préfixe d'abonnement partagé $share/<groupe>/ est ignoré.
export function topicMatches(filter: string, topic: string): boolean {
  const cleanFilter = filter.startsWith('$share/')
    ? filter.split('/').slice(2).join('/')
    : filter;

  const filterLevels = cleanFilter.split('/');
  const topicLevels = topic.split('/');

  for (let i = 0; i < filterLevels.length; i++) {
    const level = filterLevels[i];
    if (level === '#') return true;
    if (i >= topicLevels.length) return false;
    if (level !== '+' && level !== topicLevels[i]) return false;
  }
  return filterLevels.length === topicLevels.length;
}
