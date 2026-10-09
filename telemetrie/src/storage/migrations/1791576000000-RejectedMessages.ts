import { MigrationInterface, QueryRunner } from 'typeorm';

/** les messages capteurs rejetés gardés avec leur raison au lieu d'un simple log */
export class RejectedMessages1791576000000 implements MigrationInterface {
  name = 'RejectedMessages1791576000000';

  async up(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query(`
      CREATE TABLE rejected_messages (
        id          BIGSERIAL   PRIMARY KEY,
        received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
        topic       TEXT        NOT NULL,
        payload     TEXT        NOT NULL,
        reason      TEXT        NOT NULL,
        kind        TEXT        NOT NULL
          CHECK (kind IN ('unreadable', 'unknown_sensor', 'inconsistent'))
      )`);
    await queryRunner.query(
      'CREATE INDEX rejected_messages_received_idx ON rejected_messages (received_at DESC)',
    );
  }

  async down(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query('DROP TABLE rejected_messages');
  }
}
