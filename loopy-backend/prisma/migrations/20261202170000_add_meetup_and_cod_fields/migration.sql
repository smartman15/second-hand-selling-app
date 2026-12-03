-- AlterTable Orders (additive, backward-compatible)
ALTER TABLE "Orders"
    ADD COLUMN "meetup_address" TEXT,
    ADD COLUMN "meetup_latitude" DECIMAL(10,7),
    ADD COLUMN "meetup_longitude" DECIMAL(10,7),
    ADD COLUMN "meetup_place_id" VARCHAR,
    ADD COLUMN "meetup_status" VARCHAR NOT NULL DEFAULT 'PENDING',
    ADD COLUMN "meetup_agreed_at" TIMESTAMP(6),
    ADD COLUMN "meetup_deadline" TIMESTAMP(6);

-- AlterTable Rentals (additive, backward-compatible)
ALTER TABLE "Rentals"
    ADD COLUMN "meetup_address" TEXT,
    ADD COLUMN "meetup_latitude" DECIMAL(10,7),
    ADD COLUMN "meetup_longitude" DECIMAL(10,7),
    ADD COLUMN "meetup_place_id" VARCHAR,
    ADD COLUMN "meetup_status" VARCHAR NOT NULL DEFAULT 'PENDING',
    ADD COLUMN "meetup_agreed_at" TIMESTAMP(6),
    ADD COLUMN "meetup_deadline" TIMESTAMP(6);

-- CreateTable Meetup_Proposals
CREATE TABLE "Meetup_Proposals" (
    "proposal_id" UUID NOT NULL,
    "order_id" UUID,
    "rental_id" UUID,
    "proposed_by" UUID NOT NULL,
    "address_value" TEXT NOT NULL,
    "latitude" DECIMAL(10,7) NOT NULL,
    "longitude" DECIMAL(10,7) NOT NULL,
    "place_id" VARCHAR,
    "notes" TEXT,
    "proposal_status" VARCHAR NOT NULL DEFAULT 'PENDING',
    "responded_by" UUID,
    "responded_at" TIMESTAMP(6),
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Meetup_Proposals_pkey" PRIMARY KEY ("proposal_id"),
    CONSTRAINT "Meetup_Proposals_single_transaction_chk" CHECK ((order_id IS NOT NULL) <> (rental_id IS NOT NULL))
);

-- CreateIndex
CREATE INDEX "Meetup_Proposals_order_id_idx" ON "Meetup_Proposals"("order_id");
CREATE INDEX "Meetup_Proposals_rental_id_idx" ON "Meetup_Proposals"("rental_id");

-- AddForeignKey
ALTER TABLE "Meetup_Proposals" ADD CONSTRAINT "Meetup_Proposals_order_id_fkey" FOREIGN KEY ("order_id") REFERENCES "Orders"("order_id") ON DELETE CASCADE ON UPDATE CASCADE;
ALTER TABLE "Meetup_Proposals" ADD CONSTRAINT "Meetup_Proposals_rental_id_fkey" FOREIGN KEY ("rental_id") REFERENCES "Rentals"("rental_id") ON DELETE CASCADE ON UPDATE CASCADE;
ALTER TABLE "Meetup_Proposals" ADD CONSTRAINT "Meetup_Proposals_proposed_by_fkey" FOREIGN KEY ("proposed_by") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;
ALTER TABLE "Meetup_Proposals" ADD CONSTRAINT "Meetup_Proposals_responded_by_fkey" FOREIGN KEY ("responded_by") REFERENCES "Users"("user_id") ON DELETE SET NULL ON UPDATE CASCADE;
