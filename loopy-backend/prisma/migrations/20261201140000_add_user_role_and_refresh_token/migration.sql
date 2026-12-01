-- CreateEnum
CREATE TYPE "Role" AS ENUM ('USER', 'ADMIN');

-- AlterTable
ALTER TABLE "Users"
    ADD COLUMN "role" "Role" NOT NULL DEFAULT 'USER',
    ADD COLUMN "refresh_token_hash" VARCHAR;
