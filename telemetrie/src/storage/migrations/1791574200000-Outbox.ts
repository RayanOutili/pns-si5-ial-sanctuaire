import { MigrationInterface, QueryRunner } from 'typeorm';

/** l'outbox des messages à publier pour le backend */
export class Outbox1791574200000 implements MigrationInterface {
  name = 'Outbox1791574200000';

  async up(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query(`
      CREATE TABLE outbox (
        id           BIGSERIAL   PRIMARY KEY,
        topic        TEXT        NOT NULL,
        payload      TEXT        NOT NULL,
        created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
        published_at TIMESTAMPTZ
      )`);
    // le relais ne lit que les messages pas encore publiés
    await queryRunner.query(
      'CREATE INDEX outbox_pending_idx ON outbox (id) WHERE published_at IS NULL',
    );
  }

  async down(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query('DROP TABLE outbox');
  }
}
