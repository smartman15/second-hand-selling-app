-- CreateEnum
CREATE TYPE "Role" AS ENUM ('USER', 'ADMIN');

-- AlterTable
ALTER TABLE "Users"
    ADD COLUMN "role" "Role" NOT NULL DEFAULT 'USER',
    ADD COLUMN "refresh_token_hash" VARCHAR;

-- CreateIndex
CREATE UNIQUE INDEX "Addresses_one_default_per_user_idx"
    ON "Addresses"("user_id")
    WHERE "is_default" = true;
