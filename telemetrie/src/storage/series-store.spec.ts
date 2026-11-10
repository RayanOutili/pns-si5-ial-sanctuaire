import { DataSource } from 'typeorm';
import { parseSeriesQuery } from '../series/series-query';
import { SeriesService } from '../series/series.service';
import { MeasurementRecord } from './measurement-record.entity';
import { MeasurementsTable1791122400000 } from './migrations/1791122400000-MeasurementsTable';
import { Outbox1791574200000 } from './migrations/1791574200000-Outbox';
import { RejectedMessages1791576000000 } from './migrations/1791576000000-RejectedMessages';
import { OutOfSensorRange1791578400000 } from './migrations/1791578400000-OutOfSensorRange';
import { MeasurementAggregates1791580800000 } from './migrations/1791580800000-MeasurementAggregates';
import { SeriesStore } from './series-store.service';

// ces tests demandent un TimescaleDB jetable et ne tournent que si TIMESCALE_TEST_PORT est donné
// on lance l'image timescale/timescaledb latest-pg17 avec un port exposé en local et le mot de passe essai
// puis on lance jest sur ce fichier avec la variable TIMESCALE_TEST_PORT
// ils créent leur propre base et la suppriment à la fin
const port = Number(process.env.TIMESCALE_TEST_PORT);
const describeWithDb = port ? describe : describe.skip;

describeWithDb('SeriesStore sur TimescaleDB', () => {
  const dbName = `essai_series_${Date.now()}`;
  const connection = { host: '127.0.0.1', port, user: 'postgres', password: 'essai' };
  let source: DataSource;
  let store: SeriesStore;
  let service: SeriesService;

  const insert = (
    at: string,
    value: number,
    quantity = 'weight',
    subject: [string | null, string | null] = ['animal', 'loutre-1'],
    device = 'balance-1',
  ) =>
    source.query(
      `INSERT INTO measurements (recorded_at, device_id, quantity, value, unit, subject_type, subject_id)
       VALUES ($1, $2, $3, $4, $5, $6, $7)`,
      [at, device, quantity, value, quantity === 'weight' ? 'kg' : '°C', subject[0], subject[1]],
    );

  // create et drop database ne passent que depuis la base postgres
  const onAdminConnection = async (sql: string) => {
    const admin = new DataSource({
      type: 'postgres',
      host: connection.host,
      port,
      username: connection.user,
      password: connection.password,
      database: 'postgres',
    });
    await admin.initialize();
    await admin.query(sql);
    await admin.destroy();
  };

  const request = (pas: string, depuis: string, jusqua: string) =>
    parseSeriesQuery({
      type: 'animal',
      id: 'loutre-1',
      grandeur: 'weight',
      depuis,
      jusqua,
      pas,
    });

  beforeAll(async () => {
    await onAdminConnection(`CREATE DATABASE ${dbName}`);

    // même mode que l'application donc toutes les migrations dans une seule transaction
    source = new DataSource({
      type: 'postgres',
      ...connection,
      username: connection.user,
      database: dbName,
      entities: [MeasurementRecord],
      migrations: [
        MeasurementsTable1791122400000,
        Outbox1791574200000,
        RejectedMessages1791576000000,
        OutOfSensorRange1791578400000,
        MeasurementAggregates1791580800000,
      ],
      migrationsRun: true,
    });
    await source.initialize();
    store = new SeriesStore(source.getRepository(MeasurementRecord));
    service = new SeriesService(store);

    // deux jours de pesées toutes les 30 minutes dont la valeur monte avec l'heure
    for (let i = 0; i < 96; i++) {
      const at = new Date(Date.UTC(2026, 9, 1) + i * 1_800_000).toISOString();
      await insert(at, 4 + i / 100);
    }
    // une mesure d'une autre grandeur d'un autre sujet et une sans sujet qui ne doivent pas apparaître
    await insert('2026-10-01T10:00:00Z', 99, 'weight', ['animal', 'loutre-2'], 'balance-2');
    await insert('2026-10-01T10:00:00Z', 98, 'weight', [null, null], 'balance-3');
    await insert('2026-10-01T10:05:00Z', 17.5, 'water_temperature', ['animal', 'loutre-1'], 'sonde');
  });

  afterAll(async () => {
    await source?.destroy();
    await onAdminConnection(`DROP DATABASE IF EXISTS ${dbName} WITH (FORCE)`);
  });

  it('crée les deux agrégats continus avec leur politique de rafraîchissement', async () => {
    const views = await source.query(
      'SELECT view_name FROM timescaledb_information.continuous_aggregates ORDER BY view_name',
    );
    const jobs = await source.query(
      `SELECT hypertable_name FROM timescaledb_information.jobs
        WHERE proc_name = 'policy_refresh_continuous_aggregate' ORDER BY 1`,
    );

    expect(views.map((v: { view_name: string }) => v.view_name)).toEqual([
      'measurements_daily',
      'measurements_hourly',
    ]);
    expect(jobs).toHaveLength(2);
  });

  it('lit le brut trié par date et borné à droite', async () => {
    const points = await store.raw({
      subject: { type: 'animal', id: 'loutre-1' },
      quantity: 'weight',
      from: new Date('2026-10-01T00:00:00Z'),
      to: new Date('2026-10-01T02:00:00Z'),
      limit: 100,
    });

    expect(points.map((p) => p.recordedAt.toISOString())).toEqual([
      '2026-10-01T00:00:00.000Z',
      '2026-10-01T00:30:00.000Z',
      '2026-10-01T01:00:00.000Z',
      '2026-10-01T01:30:00.000Z',
    ]);
    expect(points[0]).toMatchObject({ value: 4, unit: 'kg' });
  });

  it.each([['avant'], ['après']])(
    'donne les mêmes agrégats %s le rafraîchissement des vues',
    async (moment) => {
      if (moment === 'après') {
        // ne passe pas dans une transaction donc on l'appelle ici en direct
        await source.query("CALL refresh_continuous_aggregate('measurements_hourly', NULL, NULL)");
        await source.query("CALL refresh_continuous_aggregate('measurements_daily', NULL, NULL)");
      }

      const hours = await service.series(request('heure', '2026-10-01', '2026-10-01T03:00:00Z'));

      expect(hours).toEqual([
        expect.objectContaining({ moyenne: 4.005, minimum: 4, maximum: 4.01, nombre: 2 }),
        expect.objectContaining({ moyenne: 4.025, minimum: 4.02, maximum: 4.03, nombre: 2 }),
        expect.objectContaining({ moyenne: 4.045, minimum: 4.04, maximum: 4.05, nombre: 2 }),
      ]);
      expect(hours[0]).toMatchObject({ date: new Date('2026-10-01T00:00:00Z'), unite: 'kg' });
    },
  );

  it('le brut et les agrégats comptent les mêmes mesures', async () => {
    const [from, to] = ['2026-10-01', '2026-10-03'];
    const raw = (await service.series(request('brut', from, to))) as { valeur: number }[];
    const hours = (await service.series(request('heure', from, to))) as {
      nombre: number;
      moyenne: number;
    }[];
    const days = (await service.series(request('jour', from, to))) as {
      nombre: number;
      moyenne: number;
      minimum: number;
      maximum: number;
    }[];

    // la mesure de loutre-2 et celle sans sujet sont absentes des trois lectures
    expect(raw).toHaveLength(96);
    expect(hours).toHaveLength(48);
    expect(days).toHaveLength(2);
    expect(hours.reduce((sum, h) => sum + h.nombre, 0)).toBe(96);
    expect(days.map((d) => d.nombre)).toEqual([48, 48]);
    const values = raw.map((r) => r.valeur);
    expect(days[0].minimum).toBe(Math.min(...values.slice(0, 48)));
    expect(days[0].maximum).toBe(Math.max(...values.slice(0, 48)));
    expect(days[1].moyenne).toBeCloseTo(values.slice(48).reduce((a, b) => a + b) / 48, 9);
  });

  it('garde la première tranche entière quand depuis tombe au milieu', async () => {
    const hours = await service.series(request('heure', '2026-10-01T00:40:00Z', '2026-10-01T02:00:00Z'));

    expect(hours).toEqual([
      expect.objectContaining({ date: new Date('2026-10-01T00:00:00Z'), nombre: 2 }),
      expect.objectContaining({ date: new Date('2026-10-01T01:00:00Z'), nombre: 2 }),
    ]);
  });

  it('renvoie la dernière mesure de chaque grandeur du sujet', async () => {
    const latest = await service.latest({ type: 'animal', id: 'loutre-1' });

    expect(latest).toEqual([
      {
        grandeur: 'water_temperature',
        valeur: 17.5,
        unite: '°C',
        date: new Date('2026-10-01T10:05:00Z'),
        capteur: 'sonde',
      },
      {
        grandeur: 'weight',
        valeur: 4.95,
        unite: 'kg',
        date: new Date('2026-10-02T23:30:00Z'),
        capteur: 'balance-1',
      },
    ]);
    expect(await service.latest({ type: 'enclosure', id: 'inconnu' })).toEqual([]);
  });

  it('défait proprement la migration des agrégats', async () => {
    await source.undoLastMigration();

    const views = await source.query('SELECT 1 FROM timescaledb_information.continuous_aggregates');
    expect(views).toHaveLength(0);
    await source.runMigrations();
    const again = await source.query('SELECT 1 FROM timescaledb_information.continuous_aggregates');
    expect(again).toHaveLength(2);
  });
});
