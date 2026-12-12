-- Hibernate update не заменяет старый CHECK при изменении enum.
DO $$
BEGIN
    IF to_regclass('repair_orders') IS NULL THEN
        RETURN;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = to_regclass('repair_orders')
          AND conname = 'repair_orders_repair_status_check'
          AND pg_get_constraintdef(oid) LIKE '%''READY''%'
          AND pg_get_constraintdef(oid) LIKE '%CANCELLED%'
          AND pg_get_constraintdef(oid) NOT LIKE '%COMPLETED%'
          AND pg_get_constraintdef(oid) NOT LIKE '%READY_FOR_PICKUP%'
    ) THEN
        ALTER TABLE repair_orders DROP CONSTRAINT IF EXISTS repair_orders_repair_status_check;

        UPDATE repair_orders SET repair_status = 'READY'
        WHERE repair_status IN ('READY_FOR_PICKUP', 'COMPLETED');

        ALTER TABLE repair_orders
            ADD CONSTRAINT repair_orders_repair_status_check CHECK (
                repair_status IN ('DIAGNOSING', 'WAITING_FOR_CLIENT', 'REPAIRING', 'READY', 'CANCELLED')
            );
    END IF;
END;
$$@@
