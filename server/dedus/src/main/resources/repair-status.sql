-- Hibernate update добавляет колонки, но не расширяет старый CHECK для enum.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = to_regclass('repair_orders')
          AND conname = 'repair_orders_repair_status_check'
          AND pg_get_constraintdef(oid) NOT LIKE '%CANCELLED%'
    ) THEN
        ALTER TABLE repair_orders
            DROP CONSTRAINT repair_orders_repair_status_check,
            ADD CONSTRAINT repair_orders_repair_status_check CHECK (
                repair_status IN ('DIAGNOSING', 'WAITING_FOR_CLIENT', 'REPAIRING',
                                  'READY_FOR_PICKUP', 'COMPLETED', 'CANCELLED')
            );
    END IF;
END;
$$@@
