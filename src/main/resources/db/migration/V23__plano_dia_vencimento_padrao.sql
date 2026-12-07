-- N12: vencimento padrão definido pelo ADMIN no plano.
-- Migration aditiva: não altera dados existentes; a coluna nasce vazia (o ADMIN define depois).
-- Versão 23: a V22 está reservada pela branch feature/professor-management (ainda não mergeada).
-- Segue o padrão defensivo das migrations anteriores: só altera a tabela se ela existir.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'planos') THEN
        ALTER TABLE planos ADD COLUMN IF NOT EXISTS dia_vencimento_padrao INTEGER;

        IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_planos_dia_vencimento_padrao') THEN
            ALTER TABLE planos
                ADD CONSTRAINT ck_planos_dia_vencimento_padrao
                CHECK (dia_vencimento_padrao IS NULL OR dia_vencimento_padrao BETWEEN 1 AND 28);
        END IF;
    END IF;
END $$;
