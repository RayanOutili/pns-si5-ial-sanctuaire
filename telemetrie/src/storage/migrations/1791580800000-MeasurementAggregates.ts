import { MigrationInterface, QueryRunner } from 'typeorm';

/** les agrégats continus par heure et par jour lus par l'api des séries */
export class MeasurementAggregates1791580800000 implements MigrationInterface {
  name = 'MeasurementAggregates1791580800000';

  // typeorm joue les migrations dans une seule transaction donc les vues sont créées WITH NO DATA
  // la mise en route d'un agrégat avec ses données est interdite en transaction
  // les mesures déjà en base sont reprises par la politique de rafraîchissement
  // et d'ici là l'agrégation en temps réel relit la table brute pour ce qui n'est pas encore calculé
  async up(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query(aggregate('measurements_hourly', '1 hour'));
    await queryRunner.query(aggregate('measurements_daily', '1 day'));
    // start_offset à NULL pour que l'historique et les mesures qui arrivent en retard soient repris
    await queryRunner.query(`
      SELECT add_continuous_aggregate_policy('measurements_hourly',
        start_offset      => NULL,
        end_offset        => INTERVAL '1 hour',
        schedule_interval => INTERVAL '30 minutes')`);
    await queryRunner.query(`
      SELECT add_continuous_aggregate_policy('measurements_daily',
        start_offset      => NULL,
        end_offset        => INTERVAL '1 day',
        schedule_interval => INTERVAL '1 hour')`);
  }

  async down(queryRunner: QueryRunner): Promise<void> {
    await queryRunner.query("SELECT remove_continuous_aggregate_policy('measurements_daily', if_exists => TRUE)");
    await queryRunner.query("SELECT remove_continuous_aggregate_policy('measurements_hourly', if_exists => TRUE)");
    await queryRunner.query('DROP MATERIALIZED VIEW IF EXISTS measurements_daily');
    await queryRunner.query('DROP MATERIALIZED VIEW IF EXISTS measurements_hourly');
  }
}

// mêmes filtres que la lecture brute (sujet connu) et tranches alignées sur minuit UTC
function aggregate(view: string, bucket: string): string {
  return `
    CREATE MATERIALIZED VIEW ${view}
    WITH (timescaledb.continuous, timescaledb.materialized_only = false) AS
    SELECT time_bucket(INTERVAL '${bucket}', recorded_at) AS bucket,
           subject_type,
           subject_id,
           quantity,
           min(unit)    AS unit,
           avg(value)   AS avg_value,
           min(value)   AS min_value,
           max(value)   AS max_value,
           count(*)     AS sample_count
      FROM measurements
     WHERE subject_type IS NOT NULL AND subject_id IS NOT NULL
     GROUP BY 1, 2, 3, 4
    WITH NO DATA`;
}
