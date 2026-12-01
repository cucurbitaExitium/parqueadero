package com.parqueadero.repository;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.parqueadero.model.Cuenta;
import com.parqueadero.model.Rol;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

@Repository
public class CuentaRepository {

    private final Firestore firestore;

    public CuentaRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    private CollectionReference cuentas() {
        return firestore.collection("cuentas");
    }

    public Optional<Cuenta> findByUsuario(String usuario) {
        try {
            List<QueryDocumentSnapshot> documentos = cuentas()
                    .whereEqualTo("usuario", usuario)
                    .limit(1).get().get().getDocuments();
            if (documentos.isEmpty()) return Optional.empty();
            QueryDocumentSnapshot documento = documentos.get(0);
            Cuenta cuenta = new Cuenta(
                    documento.getString("usuario"),
                    documento.getString("clave"),
                    documento.getString("correo"),
                    Rol.valueOf(documento.getString("rol")));
            cuenta.setId(documento.getId());
            return Optional.of(cuenta);
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error consultando la cuenta en Firestore", e);
        }
    }

    public boolean existsByUsuario(String usuario) {
        return findByUsuario(usuario).isPresent();
    }

    public Cuenta save(Cuenta cuenta) {
        try {
            String id = cuenta.getId();
            if (id == null || id.isBlank()) {
                id = cuenta.getUsuario();
                cuenta.setId(id);
            }
            cuentas().document(id).set(java.util.Map.of(
                    "usuario", cuenta.getUsuario(),
                    "clave", cuenta.getClave(),
                    "correo", cuenta.getCorreo(),
                    "rol", cuenta.getRol().name())).get();
            return cuenta;
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error guardando la cuenta en Firestore", e);
        }
    }
}
