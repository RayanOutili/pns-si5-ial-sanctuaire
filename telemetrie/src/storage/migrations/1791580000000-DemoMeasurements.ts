import { MigrationInterface, QueryRunner } from 'typeorm';

/** mesures de démo pour Nayla et le bassin des loutres sur les 30 derniers jours */
export class DemoMeasurements1791580000000 implements MigrationInterface {
  name = 'DemoMeasurements1791580000000';

  async up(queryRunner: QueryRunner): Promise<void> {
    // pesées de Nayla sur les 30 derniers jours autour de 9.5 kg
    await queryRunner.query(`
      INSERT INTO measurements (recorded_at, device_id, quantity, value, unit, subject_type, subject_id)
      SELECT
        (CURRENT_DATE - (s || ' days')::interval) + time '08:00:00' AS recorded_at,
        'b12' AS device_id,
        'weight' AS quantity,
        ROUND((9.3 + 0.3 * SIN(s) + 0.1 * (s % 3))::numeric, 2) AS value,
        'kg' AS unit,
        'animal' AS subject_type,
        'nayla' AS subject_id
      FROM generate_series(0, 29) AS s
      ON CONFLICT DO NOTHING
    `);

    // température de l'eau du bassin des loutres
    await queryRunner.query(`
      INSERT INTO measurements (recorded_at, device_id, quantity, value, unit, subject_type, subject_id)
      SELECT
        (CURRENT_DATE - (s || ' days')::interval) + time '10:00:00' AS recorded_at,
        't7' AS device_id,
        'water_temperature' AS quantity,
        ROUND((18.5 + 1.2 * COS(s))::numeric, 1) AS value,
        '°C' AS unit,
        'enclosure' AS subject_type,
        'bassin-loutres' AS subject_id
      FROM generate_series(0, 29) AS s
      ON CONFLICT DO NOTHING
    `);
  }

  async down(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query("DELETE FROM measurements WHERE device_id IN ('b12', 't7')");
  }
}
