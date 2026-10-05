import { topicMatches } from './topic-matches';

describe('topicMatches', () => {
  it('accepte un topic couvert par #', () => {
    expect(topicMatches('capteurs/#', 'capteurs/sonde-bassin/t7')).toBe(true);
  });

  it('accepte un topic couvert par +', () => {
    expect(topicMatches('capteurs/+/t7', 'capteurs/sonde-bassin/t7')).toBe(true);
  });

  it('ignore le préfixe d\'abonnement partagé', () => {
    expect(topicMatches('$share/telemetry/capteurs/#', 'capteurs/sonde-bassin/t7')).toBe(true);
  });

  it('refuse un topic d\'une autre branche', () => {
    expect(topicMatches('capteurs/#', 'evenements/mesures')).toBe(false);
  });

  it('refuse un topic plus court ou plus long que le filtre', () => {
    expect(topicMatches('capteurs/+', 'capteurs/sonde-bassin/t7')).toBe(false);
    expect(topicMatches('capteurs/+/t7/x', 'capteurs/sonde-bassin/t7')).toBe(false);
  });
});
