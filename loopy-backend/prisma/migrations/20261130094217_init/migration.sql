-- CreateTable
CREATE TABLE "Users" (
    "user_id" UUID NOT NULL,
    "username" VARCHAR NOT NULL,
    "email" VARCHAR NOT NULL,
    "password_hash" VARCHAR NOT NULL,
    "name" VARCHAR NOT NULL,
    "date_of_birth" DATE,
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Users_pkey" PRIMARY KEY ("user_id")
);

-- CreateTable
CREATE TABLE "Addresses" (
    "address_id" UUID NOT NULL,
    "user_id" UUID NOT NULL,
    "address_value" TEXT NOT NULL,
    "latitude" DECIMAL(10,7),
    "longitude" DECIMAL(10,7),
    "place_id" VARCHAR,
    "is_default" BOOLEAN NOT NULL DEFAULT false,

    CONSTRAINT "Addresses_pkey" PRIMARY KEY ("address_id")
);

-- CreateTable
CREATE TABLE "Categories" (
    "category_id" UUID NOT NULL,
    "category_name" VARCHAR NOT NULL,

    CONSTRAINT "Categories_pkey" PRIMARY KEY ("category_id")
);

-- CreateTable
CREATE TABLE "Items" (
    "item_id" UUID NOT NULL,
    "owner_id" UUID NOT NULL,
    "category_id" UUID NOT NULL,
    "item_name" VARCHAR NOT NULL,
    "description" TEXT,
    "condition" VARCHAR NOT NULL,
    "original_price" DECIMAL(12,2) NOT NULL,
    "selling_price" DECIMAL(12,2),
    "rental_price" DECIMAL(12,2),
    "transaction_type" VARCHAR NOT NULL,
    "item_status" VARCHAR NOT NULL,
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(6) NOT NULL,

    CONSTRAINT "Items_pkey" PRIMARY KEY ("item_id")
);

-- CreateTable
CREATE TABLE "Item_Images" (
    "image_id" UUID NOT NULL,
    "item_id" UUID NOT NULL,
    "image_url" TEXT NOT NULL,

    CONSTRAINT "Item_Images_pkey" PRIMARY KEY ("image_id")
);

-- CreateTable
CREATE TABLE "Specifications" (
    "spec_id" UUID NOT NULL,
    "item_id" UUID NOT NULL,
    "spec_name" VARCHAR NOT NULL,
    "spec_value" TEXT NOT NULL,

    CONSTRAINT "Specifications_pkey" PRIMARY KEY ("spec_id")
);

-- CreateTable
CREATE TABLE "Orders" (
    "order_id" UUID NOT NULL,
    "item_id" UUID NOT NULL,
    "buyer_id" UUID NOT NULL,
    "owner_id" UUID NOT NULL,
    "shipping_address" TEXT NOT NULL,
    "order_price" DECIMAL(12,2) NOT NULL,
    "total_payment" DECIMAL(12,2) NOT NULL,
    "order_status" VARCHAR NOT NULL,
    "payment_deadline" TIMESTAMP(6) NOT NULL,
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Orders_pkey" PRIMARY KEY ("order_id")
);

-- CreateTable
CREATE TABLE "Rentals" (
    "rental_id" UUID NOT NULL,
    "item_id" UUID NOT NULL,
    "renter_id" UUID NOT NULL,
    "owner_id" UUID NOT NULL,
    "start_date" DATE NOT NULL,
    "end_date" DATE NOT NULL,
    "rental_price" DECIMAL(12,2) NOT NULL,
    "total_payment" DECIMAL(12,2) NOT NULL,
    "shipping_address" TEXT NOT NULL,
    "rental_status" VARCHAR NOT NULL,
    "payment_deadline" TIMESTAMP(6) NOT NULL,
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Rentals_pkey" PRIMARY KEY ("rental_id")
);

-- CreateTable
CREATE TABLE "Payments" (
    "payment_id" UUID NOT NULL,
    "order_id" UUID,
    "rental_id" UUID,
    "rental_extension_id" UUID,
    "penalty_id" UUID,
    "user_id" UUID NOT NULL,
    "payment_method" VARCHAR NOT NULL,
    "payment_amount" DECIMAL(12,2) NOT NULL,
    "proof_url" TEXT,
    "payment_status" VARCHAR NOT NULL,
    "verified_by" UUID,
    "verified_at" TIMESTAMP(6),
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Payments_pkey" PRIMARY KEY ("payment_id")
);

-- CreateTable
CREATE TABLE "Shipments" (
    "shipment_id" UUID NOT NULL,
    "order_id" UUID,
    "rental_id" UUID,
    "shipment_type" VARCHAR NOT NULL,
    "tracking_number" VARCHAR,
    "shipment_status" VARCHAR NOT NULL,
    "shipped_at" TIMESTAMP(6),
    "delivered_at" TIMESTAMP(6),

    CONSTRAINT "Shipments_pkey" PRIMARY KEY ("shipment_id")
);

-- CreateTable
CREATE TABLE "Cancellation_Requests" (
    "cancellation_id" UUID NOT NULL,
    "order_id" UUID,
    "rental_id" UUID,
    "user_id" UUID NOT NULL,
    "cancellation_reason" TEXT NOT NULL,
    "request_status" VARCHAR NOT NULL,
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Cancellation_Requests_pkey" PRIMARY KEY ("cancellation_id")
);

-- CreateTable
CREATE TABLE "Refunds" (
    "refund_id" UUID NOT NULL,
    "payment_id" UUID NOT NULL,
    "cancellation_id" UUID NOT NULL,
    "refund_amount" DECIMAL(12,2) NOT NULL,
    "refund_status" VARCHAR NOT NULL,
    "refund_details" JSONB,
    "processed_at" TIMESTAMP(6),

    CONSTRAINT "Refunds_pkey" PRIMARY KEY ("refund_id")
);

-- CreateTable
CREATE TABLE "Rental_Extensions" (
    "extension_id" UUID NOT NULL,
    "rental_id" UUID NOT NULL,
    "renter_id" UUID NOT NULL,
    "requested_end_date" DATE NOT NULL,
    "additional_cost" DECIMAL(12,2) NOT NULL,
    "extension_status" VARCHAR NOT NULL,
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Rental_Extensions_pkey" PRIMARY KEY ("extension_id")
);

-- CreateTable
CREATE TABLE "Penalties" (
    "penalty_id" UUID NOT NULL,
    "rental_id" UUID NOT NULL,
    "late_hours" INTEGER NOT NULL,
    "penalty_percentage" DECIMAL(5,2) NOT NULL,
    "penalty_amount" DECIMAL(12,2) NOT NULL,
    "payment_status" VARCHAR NOT NULL,
    "paid_at" TIMESTAMP(6),

    CONSTRAINT "Penalties_pkey" PRIMARY KEY ("penalty_id")
);

-- CreateTable
CREATE TABLE "Reviews" (
    "review_id" UUID NOT NULL,
    "user_id" UUID NOT NULL,
    "order_id" UUID,
    "rental_id" UUID,
    "rating" INTEGER NOT NULL,
    "review_desc" TEXT,
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Reviews_pkey" PRIMARY KEY ("review_id")
);

-- CreateTable
CREATE TABLE "Notifications" (
    "notification_id" UUID NOT NULL,
    "user_id" UUID NOT NULL,
    "title" VARCHAR NOT NULL,
    "message" TEXT NOT NULL,
    "related_transaction_id" UUID NOT NULL,
    "is_read" BOOLEAN NOT NULL DEFAULT false,
    "created_at" TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Notifications_pkey" PRIMARY KEY ("notification_id")
);

-- CreateIndex
CREATE UNIQUE INDEX "Users_username_key" ON "Users"("username");

-- CreateIndex
CREATE UNIQUE INDEX "Users_email_key" ON "Users"("email");

-- CreateIndex
CREATE UNIQUE INDEX "Categories_category_name_key" ON "Categories"("category_name");

-- AddForeignKey
ALTER TABLE "Addresses" ADD CONSTRAINT "Addresses_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "Users"("user_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Items" ADD CONSTRAINT "Items_owner_id_fkey" FOREIGN KEY ("owner_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Items" ADD CONSTRAINT "Items_category_id_fkey" FOREIGN KEY ("category_id") REFERENCES "Categories"("category_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Item_Images" ADD CONSTRAINT "Item_Images_item_id_fkey" FOREIGN KEY ("item_id") REFERENCES "Items"("item_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Specifications" ADD CONSTRAINT "Specifications_item_id_fkey" FOREIGN KEY ("item_id") REFERENCES "Items"("item_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Orders" ADD CONSTRAINT "Orders_item_id_fkey" FOREIGN KEY ("item_id") REFERENCES "Items"("item_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Orders" ADD CONSTRAINT "Orders_buyer_id_fkey" FOREIGN KEY ("buyer_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Orders" ADD CONSTRAINT "Orders_owner_id_fkey" FOREIGN KEY ("owner_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Rentals" ADD CONSTRAINT "Rentals_item_id_fkey" FOREIGN KEY ("item_id") REFERENCES "Items"("item_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Rentals" ADD CONSTRAINT "Rentals_renter_id_fkey" FOREIGN KEY ("renter_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Rentals" ADD CONSTRAINT "Rentals_owner_id_fkey" FOREIGN KEY ("owner_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Payments" ADD CONSTRAINT "Payments_order_id_fkey" FOREIGN KEY ("order_id") REFERENCES "Orders"("order_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Payments" ADD CONSTRAINT "Payments_rental_id_fkey" FOREIGN KEY ("rental_id") REFERENCES "Rentals"("rental_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Payments" ADD CONSTRAINT "Payments_rental_extension_id_fkey" FOREIGN KEY ("rental_extension_id") REFERENCES "Rental_Extensions"("extension_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Payments" ADD CONSTRAINT "Payments_penalty_id_fkey" FOREIGN KEY ("penalty_id") REFERENCES "Penalties"("penalty_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Payments" ADD CONSTRAINT "Payments_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Payments" ADD CONSTRAINT "Payments_verified_by_fkey" FOREIGN KEY ("verified_by") REFERENCES "Users"("user_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Shipments" ADD CONSTRAINT "Shipments_order_id_fkey" FOREIGN KEY ("order_id") REFERENCES "Orders"("order_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Shipments" ADD CONSTRAINT "Shipments_rental_id_fkey" FOREIGN KEY ("rental_id") REFERENCES "Rentals"("rental_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Cancellation_Requests" ADD CONSTRAINT "Cancellation_Requests_order_id_fkey" FOREIGN KEY ("order_id") REFERENCES "Orders"("order_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Cancellation_Requests" ADD CONSTRAINT "Cancellation_Requests_rental_id_fkey" FOREIGN KEY ("rental_id") REFERENCES "Rentals"("rental_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Cancellation_Requests" ADD CONSTRAINT "Cancellation_Requests_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Refunds" ADD CONSTRAINT "Refunds_payment_id_fkey" FOREIGN KEY ("payment_id") REFERENCES "Payments"("payment_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Refunds" ADD CONSTRAINT "Refunds_cancellation_id_fkey" FOREIGN KEY ("cancellation_id") REFERENCES "Cancellation_Requests"("cancellation_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Rental_Extensions" ADD CONSTRAINT "Rental_Extensions_rental_id_fkey" FOREIGN KEY ("rental_id") REFERENCES "Rentals"("rental_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Rental_Extensions" ADD CONSTRAINT "Rental_Extensions_renter_id_fkey" FOREIGN KEY ("renter_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Penalties" ADD CONSTRAINT "Penalties_rental_id_fkey" FOREIGN KEY ("rental_id") REFERENCES "Rentals"("rental_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Reviews" ADD CONSTRAINT "Reviews_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Reviews" ADD CONSTRAINT "Reviews_order_id_fkey" FOREIGN KEY ("order_id") REFERENCES "Orders"("order_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Reviews" ADD CONSTRAINT "Reviews_rental_id_fkey" FOREIGN KEY ("rental_id") REFERENCES "Rentals"("rental_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Notifications" ADD CONSTRAINT "Notifications_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "Users"("user_id") ON DELETE RESTRICT ON UPDATE CASCADE;
