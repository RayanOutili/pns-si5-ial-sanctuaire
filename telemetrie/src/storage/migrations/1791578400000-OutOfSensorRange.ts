import { MigrationInterface, QueryRunner } from 'typeorm';

/** nouveau type de rejet pour une valeur hors de la plage de mesure du capteur */
export class OutOfSensorRange1791578400000 implements MigrationInterface {
  name = 'OutOfSensorRange1791578400000';

  async up(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query(
      'ALTER TABLE rejected_messages DROP CONSTRAINT rejected_messages_kind_check',
    );
    await queryRunner.query(`
      ALTER TABLE rejected_messages ADD CONSTRAINT rejected_messages_kind_check
        CHECK (kind IN ('unreadable', 'unknown_sensor', 'inconsistent', 'out_of_sensor_range'))`);
  }

  async down(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query(
      'ALTER TABLE rejected_messages DROP CONSTRAINT rejected_messages_kind_check',
    );
    await queryRunner.query(`
      ALTER TABLE rejected_messages ADD CONSTRAINT rejected_messages_kind_check
        CHECK (kind IN ('unreadable', 'unknown_sensor', 'inconsistent'))`);
  }
}
