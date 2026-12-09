CREATE TABLE IF NOT EXISTS usuarios (username TEXT PRIMARY KEY,password TEXT NOT NULL,nombreCompleto TEXT NOT NULL,rol TEXT NOT NULL,categoriaCargo TEXT NOT NULL,email TEXT NOT NULL,telefono TEXT,direccion TEXT,ubicacionBodega TEXT,fotoPerfilUrl TEXT,fechaRegistro TEXT,horaInicioSesion TEXT);
CREATE TABLE IF NOT EXISTS configuracion (clave TEXT PRIMARY KEY,valor TEXT);

CREATE TABLE IF NOT EXISTS usuarios_eliminados (
    username TEXT PRIMARY KEY COLLATE NOCASE,
    fechaEliminacion TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
