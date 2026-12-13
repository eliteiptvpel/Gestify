package com.gestor.clientes.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper(context: Context) : SQLiteOpenHelper(context, NOME, null, VERSAO) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE clientes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nome TEXT NOT NULL,
                whatsapp TEXT NOT NULL,
                vencimento TEXT NOT NULL,
                valor INTEGER NOT NULL DEFAULT 0,
                periodo INTEGER NOT NULL DEFAULT 1,
                painel TEXT NOT NULL DEFAULT '',
                pontos INTEGER NOT NULL DEFAULT 0,
                creditos INTEGER NOT NULL DEFAULT 0,
                observacoes TEXT NOT NULL DEFAULT '',
                status_modo TEXT NOT NULL DEFAULT 'auto',
                criado_em TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE pagamentos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                cliente_id INTEGER NOT NULL,
                data TEXT NOT NULL,
                valor INTEGER NOT NULL,
                desconto INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(cliente_id) REFERENCES clientes(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_pagamentos_cliente ON pagamentos(cliente_id)")
        db.execSQL("CREATE INDEX idx_pagamentos_data ON pagamentos(data)")
        db.execSQL(
            """
            CREATE TABLE custos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                data TEXT NOT NULL,
                valor INTEGER NOT NULL,
                descricao TEXT NOT NULL DEFAULT '',
                painel TEXT NOT NULL DEFAULT '',
                creditos INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_custos_data ON custos(data)")
        db.execSQL(
            """
            CREATE TABLE consumos_creditos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                cliente_id INTEGER NOT NULL,
                painel TEXT NOT NULL DEFAULT '',
                creditos INTEGER NOT NULL DEFAULT 0,
                data TEXT NOT NULL,
                FOREIGN KEY(cliente_id) REFERENCES clientes(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_consumos_painel ON consumos_creditos(painel)")
        db.execSQL(
            """
            CREATE TABLE ajustes_creditos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                painel TEXT NOT NULL DEFAULT '',
                creditos INTEGER NOT NULL DEFAULT 0,
                data TEXT NOT NULL,
                descricao TEXT NOT NULL DEFAULT '',
                tipo TEXT NOT NULL DEFAULT 'saldo'
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_ajustes_painel ON ajustes_creditos(painel)")
        db.execSQL(
            """
            CREATE TABLE custos_creditos (
                painel TEXT PRIMARY KEY,
                custo_centavos INTEGER NOT NULL DEFAULT 0,
                url TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE ganhos_extras (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                data TEXT NOT NULL,
                valor INTEGER NOT NULL,
                descricao TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_ganhos_data ON ganhos_extras(data)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE clientes ADD COLUMN painel TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE clientes ADD COLUMN pontos INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 4) {
            db.execSQL(
                """
                CREATE TABLE custos (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    data TEXT NOT NULL,
                    valor INTEGER NOT NULL,
                    descricao TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX idx_custos_data ON custos(data)")
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE custos ADD COLUMN painel TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE custos ADD COLUMN creditos INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 7) {
            db.execSQL("ALTER TABLE clientes ADD COLUMN creditos INTEGER NOT NULL DEFAULT 0")
            db.execSQL(
                """
                CREATE TABLE consumos_creditos (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    cliente_id INTEGER NOT NULL,
                    painel TEXT NOT NULL DEFAULT '',
                    creditos INTEGER NOT NULL DEFAULT 0,
                    data TEXT NOT NULL,
                    FOREIGN KEY(cliente_id) REFERENCES clientes(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX idx_consumos_painel ON consumos_creditos(painel)")
        }
        if (oldVersion < 8) {
            db.execSQL(
                """
                CREATE TABLE ajustes_creditos (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    painel TEXT NOT NULL DEFAULT '',
                    creditos INTEGER NOT NULL DEFAULT 0,
                    data TEXT NOT NULL,
                    descricao TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX idx_ajustes_painel ON ajustes_creditos(painel)")
        }
        if (oldVersion < 10) {
            // Migração 1.0.2: permite editar adquiridos/consumidos sem apagar dados.
            db.execSQL(
                "ALTER TABLE ajustes_creditos ADD COLUMN tipo TEXT NOT NULL DEFAULT 'saldo'"
            )
        }
        if (oldVersion < 11) {
            // Custo por crédito de cada painel e ganhos extras, sem apagar dados.
            db.execSQL(
                """
                CREATE TABLE custos_creditos (
                    painel TEXT PRIMARY KEY,
                    custo_centavos INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE ganhos_extras (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    data TEXT NOT NULL,
                    valor INTEGER NOT NULL,
                    descricao TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX idx_ganhos_data ON ganhos_extras(data)")
        }
        if (oldVersion < 12) {
            // Endereço (URL) de cada painel, sem apagar dados.
            db.execSQL(
                "ALTER TABLE custos_creditos ADD COLUMN url TEXT NOT NULL DEFAULT ''"
            )
        }
        if (oldVersion < 9) {
            // Limpeza única da migração para a 1.0.0 (versão 9 do banco).
            // A partir da 1.0.0, atualizações NUNCA devem apagar dados:
            // clientes, pagamentos, custos, consumos e ajustes são preservados.
            db.execSQL("DELETE FROM pagamentos")
            db.execSQL("DELETE FROM consumos_creditos")
            db.execSQL("DELETE FROM ajustes_creditos")
            db.execSQL("DELETE FROM custos")
            db.execSQL("DELETE FROM clientes")
            db.execSQL(
                "DELETE FROM sqlite_sequence WHERE name IN " +
                    "('clientes', 'pagamentos', 'custos', 'consumos_creditos', 'ajustes_creditos')"
            )
        }
    }

    companion object {
        private const val NOME = "gestor_clientes.db"
        private const val VERSAO = 12
    }
}
