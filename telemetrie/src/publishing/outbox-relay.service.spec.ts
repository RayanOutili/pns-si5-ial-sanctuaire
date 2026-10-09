import { MqttService } from '../mqtt/mqtt.service';
import { OutboxStore } from '../storage/outbox-store.service';
import { OutboxRelay } from './outbox-relay.service';

describe('OutboxRelay', () => {
  const message = (id: string) => ({ id, topic: 'evenements/mesures', payload: `{"n":${id}}` });
  let outbox: { pending: jest.Mock; markPublished: jest.Mock; purgePublishedBefore: jest.Mock };
  let mqtt: { publish: jest.Mock };
  let relay: OutboxRelay;

  beforeEach(() => {
    outbox = {
      pending: jest.fn().mockResolvedValue([message('1'), message('2')]),
      markPublished: jest.fn().mockResolvedValue(undefined),
      purgePublishedBefore: jest.fn().mockResolvedValue(undefined),
    };
    mqtt = { publish: jest.fn().mockResolvedValue(undefined) };
    relay = new OutboxRelay(outbox as unknown as OutboxStore, mqtt as unknown as MqttService);
  });

  it('publie les messages en attente dans l\'ordre en QoS 1 puis les marque comme envoyés', async () => {
    await relay.kick();

    expect(mqtt.publish.mock.calls).toEqual([
      ['evenements/mesures', '{"n":1}', { qos: 1 }],
      ['evenements/mesures', '{"n":2}', { qos: 1 }],
    ]);
    expect(outbox.markPublished.mock.calls).toEqual([['1'], ['2']]);
  });

  it('s\'arrête au premier échec sans marquer le message pour le republier plus tard', async () => {
    mqtt.publish.mockRejectedValueOnce(new Error('broker indisponible'));

    await relay.kick();

    expect(mqtt.publish).toHaveBeenCalledTimes(1);
    expect(outbox.markPublished).not.toHaveBeenCalled();
  });

  it('ne lance pas deux passes en même temps', async () => {
    await Promise.all([relay.kick(), relay.kick()]);

    expect(outbox.pending).toHaveBeenCalledTimes(1);
  });
});
