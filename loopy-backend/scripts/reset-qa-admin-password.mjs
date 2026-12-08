import 'dotenv/config';
import bcrypt from 'bcrypt';
import pg from 'pg';
import readline from 'node:readline';

const { Client } = pg;
const TARGET_USERNAME = 'qa_admin_1';
const BCRYPT_ROUNDS = 10;

function promptHidden(question) {
  return new Promise((resolve) => {
    const rl = readline.createInterface({
      input: process.stdin,
      output: process.stdout,
    });
    const stdin = process.stdin;
    const onData = (char) => {
      const str = char.toString('utf8');
      if (str === '\n' || str === '\r' || str === '\u0004') {
        stdin.removeListener('data', onData);
      } else {
        process.stdout.clearLine(0);
        process.stdout.cursorTo(0);
        process.stdout.write(question);
      }
    };
    stdin.on('data', onData);
    rl.question(question, (answer) => {
      rl.close();
      process.stdout.write('\n');
      resolve(answer);
    });
  });
}

async function main() {
  if (!process.env.DATABASE_URL) {
    throw new Error('DATABASE_URL tidak ditemukan di environment.');
  }

  const newPassword = await promptHidden(
    `Masukkan password baru untuk ${TARGET_USERNAME} (min 8 karakter): `,
  );
  if (!newPassword || newPassword.length < 8) {
    throw new Error('Password baru minimal 8 karakter.');
  }

  const passwordHash = await bcrypt.hash(newPassword, BCRYPT_ROUNDS);
  const client = new Client({ connectionString: process.env.DATABASE_URL });
  await client.connect();

  try {
    await client.query('BEGIN');

    const checkRes = await client.query(
      'SELECT user_id, role FROM "Users" WHERE username = $1',
      [TARGET_USERNAME],
    );

    if (checkRes.rowCount !== 1) {
      throw new Error(
        `Eksekusi dibatalkan: ditemukan ${checkRes.rowCount} baris untuk username ${TARGET_USERNAME} (harus tepat 1).`,
      );
    }

    const target = checkRes.rows[0];
    if (target.role !== 'ADMIN') {
      throw new Error(
        `Eksekusi dibatalkan: role akun ${TARGET_USERNAME} adalah ${target.role}, bukan ADMIN.`,
      );
    }

    const updateRes = await client.query(
      'UPDATE "Users" SET password_hash = $1, refresh_token_hash = NULL WHERE user_id = $2 AND username = $3 AND role = $4',
      [passwordHash, target.user_id, TARGET_USERNAME, 'ADMIN'],
    );

    if (updateRes.rowCount !== 1) {
      throw new Error(
        `Eksekusi dibatalkan: jumlah baris yang diperbarui adalah ${updateRes.rowCount} (harus tepat 1).`,
      );
    }

    await client.query('COMMIT');
    console.log(
      `RESET_OK: password_hash diperbarui & refresh_token_hash dikosongkan untuk ${TARGET_USERNAME} (1 baris).`,
    );
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    await client.end();
  }
}

main().catch((err) => {
  console.error('RESET_ABORTED:', err.message);
  process.exit(1);
});
