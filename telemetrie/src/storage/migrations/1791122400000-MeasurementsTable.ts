import { MigrationInterface, QueryRunner } from 'typeorm';

/** la table des mesures en hypertable TimescaleDB, reprise de l'ancien init.sql */
export class MeasurementsTable1791122400000 implements MigrationInterface {
  name = 'MeasurementsTable1791122400000';

  // tout est en IF NOT EXISTS pour passer sans rien changer sur une base créée par init.sql
  async up(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query('CREATE EXTENSION IF NOT EXISTS timescaledb');
    // une mesure par capteur grandeur et instant donc un message reçu deux fois n'est gardé qu'une fois
    await queryRunner.query(`
      CREATE TABLE IF NOT EXISTS measurements (
        recorded_at  TIMESTAMPTZ      NOT NULL,
        device_id    TEXT             NOT NULL,
        quantity     TEXT             NOT NULL,
        value        DOUBLE PRECISION NOT NULL,
        unit         TEXT             NOT NULL,
        subject_type TEXT,
        subject_id   TEXT,
        PRIMARY KEY (recorded_at, device_id, quantity)
      )`);
    await queryRunner.query(
      "SELECT create_hypertable('measurements', by_range('recorded_at'), if_not_exists => TRUE)",
    );
    await queryRunner.query(`
      CREATE INDEX IF NOT EXISTS measurements_subject_idx
        ON measurements (subject_id, quantity, recorded_at DESC)`);
  }

  async down(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query('DROP TABLE IF EXISTS measurements');
  }
}
