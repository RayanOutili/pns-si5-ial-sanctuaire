import configuration from '../config/configuration';
import { loadContract } from '../contracts/load-contract';
import { HEARTBEAT_TOPIC, heartbeatMessage } from './heartbeat-message';

describe('message de battement de cœur', () => {
  const validate = loadContract(configuration().contractsDir, 'telemetrie-vie.schema.json');

  it('produit un message conforme au contrat partagé avec le backend', () => {
    const result = validate(heartbeatMessage(new Date('2026-10-18T10:00:00Z')));

    expect(result).toEqual({ valid: true, value: expect.any(Object) });
  });

  it('porte le nom du service et la date d\'envoi', () => {
    expect(heartbeatMessage(new Date('2026-10-18T10:00:00.250Z'))).toEqual({
      service: 'telemetry',
      sentAt: '2026-10-18T10:00:00.250Z',
    });
  });

  it('est publié sur evenements/telemetrie/vie', () => {
    expect(HEARTBEAT_TOPIC).toBe('evenements/telemetrie/vie');
  });

  it('le contrat refuse un message sans date ou avec un champ en trop', () => {
    expect(validate({ service: 'telemetry' }).valid).toBe(false);
    expect(validate({ service: 'telemetry', sentAt: 'hier' }).valid).toBe(false);
    expect(validate({ ...heartbeatMessage(new Date()), extra: 1 }).valid).toBe(false);
  });
});
