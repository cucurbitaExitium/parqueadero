package com.parqueadero.repository;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.WriteResult;
import com.parqueadero.model.Espacio;
import com.parqueadero.model.TipoVehiculo;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

@Repository
public class EspacioRepository {

    private final Firestore firestore;

    public EspacioRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    private CollectionReference espacios() {
        return firestore.collection("espacios");
    }

    public List<Espacio> findAllByOrderByCodigoAsc() {
        try {
            List<QueryDocumentSnapshot> documentos = espacios().orderBy("codigo").get().get().getDocuments();
            List<Espacio> resultado = new ArrayList<>();
            for (DocumentSnapshot documento : documentos) {
                resultado.add(convertir(documento));
            }
            return resultado;
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error consultando los espacios en Firestore", e);
        }
    }

    public List<Espacio> findByTipoAndOcupadoFalseOrderByCodigoAsc(TipoVehiculo tipo) {
        try {
            List<QueryDocumentSnapshot> documentos = espacios()
                    .whereEqualTo("tipo", tipo.name())
                    .whereEqualTo("ocupado", false)
                    .orderBy("codigo")
                    .get().get().getDocuments();
            List<Espacio> resultado = new ArrayList<>();
            for (DocumentSnapshot documento : documentos) {
                resultado.add(convertir(documento));
            }
            return resultado;
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error buscando espacios disponibles", e);
        }
    }

    public long countByTipo(TipoVehiculo tipo) {
        try {
            return espacios().whereEqualTo("tipo", tipo.name()).get().get().size();
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error contando espacios", e);
        }
    }

    public long countByTipoAndOcupadoTrue(TipoVehiculo tipo) {
        try {
            return espacios().whereEqualTo("tipo", tipo.name()).whereEqualTo("ocupado", true).get().get().size();
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error contando espacios ocupados", e);
        }
    }

    public long count() {
        try {
            return espacios().get().get().size();
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error contando espacios", e);
        }
    }

    public void save(Espacio espacio) {
        try {
            ApiFuture<WriteResult> futuro = espacios().document(espacio.getCodigo()).set(java.util.Map.of(
                    "codigo", espacio.getCodigo(),
                    "tipo", espacio.getTipo().name(),
                    "ocupado", espacio.isOcupado()));
            futuro.get();
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error guardando el espacio en Firestore", e);
        }
    }

    public void saveAll(List<Espacio> espacios) {
        for (Espacio espacio : espacios) {
            save(espacio);
        }
    }

    private Espacio convertir(DocumentSnapshot documento) {
        Espacio espacio = new Espacio();
        espacio.setCodigo(documento.getString("codigo"));
        espacio.setTipo(TipoVehiculo.valueOf(documento.getString("tipo")));
        espacio.setOcupado(Boolean.TRUE.equals(documento.getBoolean("ocupado")));
        return espacio;
    }
}
