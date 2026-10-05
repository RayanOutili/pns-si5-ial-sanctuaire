import Ajv from 'ajv';
import { readFileSync } from 'fs';
import { join } from 'path';

// Charge un schéma du dossier contrats (partagé avec le backend) et renvoie
// une fonction qui vérifie qu'une donnée le respecte
export function loadContract<T>(contractsDir: string, fileName: string) {
  const schema = JSON.parse(readFileSync(join(contractsDir, fileName), 'utf-8'));
  const validate = new Ajv({ allErrors: true }).compile<T>(schema);

  return (data: unknown): { valid: true; value: T } | { valid: false; errors: string } => {
    if (validate(data)) return { valid: true, value: data };
    const errors = (validate.errors ?? [])
      .map((e) => `${e.instancePath || '/'} ${e.message}`)
      .join(', ');
    return { valid: false, errors };
  };
}
