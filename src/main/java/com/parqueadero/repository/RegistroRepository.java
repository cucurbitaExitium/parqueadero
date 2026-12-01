package com.parqueadero.repository;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.parqueadero.model.Espacio;
import com.parqueadero.model.Registro;
import com.parqueadero.model.TipoVehiculo;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

@Repository
public class RegistroRepository {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private final Firestore firestore;

    public RegistroRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    private CollectionReference registros() {
        return firestore.collection("registros");
    }

    public Optional<Registro> findByPlacaAndHoraSalidaIsNull(String placa) {
        try {
            List<QueryDocumentSnapshot> documentos = registros()
                    .whereEqualTo("placa", placa)
                    .whereEqualTo("horaSalida", null)
                    .limit(1).get().get().getDocuments();
            return documentos.isEmpty() ? Optional.empty() : Optional.of(convertir(documentos.get(0)));
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error buscando el registro activo", e);
        }
    }

    public List<Registro> findByHoraSalidaIsNullOrderByHoraEntradaDesc() {
        try {
            List<QueryDocumentSnapshot> documentos = registros()
                    .whereEqualTo("horaSalida", null)
                    .get().get().getDocuments();
            List<Registro> resultado = documentos.stream().map(this::convertir).toList();
            return new ArrayList<>(resultado.stream()
                    .sorted(Comparator.comparing(Registro::getHoraEntrada).reversed())
                    .toList());
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error consultando vehículos dentro", e);
        }
    }

    public List<Registro> findTop50ByHoraSalidaIsNotNullOrderByHoraSalidaDesc() {
        try {
            List<QueryDocumentSnapshot> documentos = registros().get().get().getDocuments();
            return documentos.stream()
                    .map(this::convertir)
                    .filter(registro -> registro.getHoraSalida() != null)
                    .sorted(Comparator.comparing(Registro::getHoraSalida).reversed())
                    .limit(50)
                    .toList();
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error consultando el historial", e);
        }
    }

    public long deleteByHoraSalidaIsNotNull() {
        try {
            List<QueryDocumentSnapshot> documentos = registros().get().get().getDocuments();
            long eliminados = 0;
            for (DocumentSnapshot documento : documentos) {
                if (documento.getString("horaSalida") != null) {
                    documento.getReference().delete().get();
                    eliminados++;
                }
            }
            return eliminados;
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error borrando el historial", e);
        }
    }

    public BigDecimal sumarIngresosDesde(LocalDateTime desde) {
        try {
            BigDecimal total = BigDecimal.ZERO;
            for (DocumentSnapshot documento : registros().get().get().getDocuments()) {
                String salida = documento.getString("horaSalida");
                if (salida == null) continue;
                LocalDateTime horaSalida = LocalDateTime.parse(salida, FORMATO);
                if (!horaSalida.isBefore(desde)) {
                    String valor = documento.getString("valorPagado");
                    if (valor != null) total = total.add(new BigDecimal(valor));
                }
            }
            return total;
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error sumando ingresos", e);
        }
    }

    public Registro save(Registro registro) {
        try {
            String id = registro.getId();
            if (id == null || id.isBlank()) {
                id = registros().document().getId();
                registro.setId(id);
            }

            Map<String, Object> datos = new HashMap<>();
            datos.put("placa", registro.getPlaca());
            datos.put("nombre", registro.getNombre());
            datos.put("tipo", registro.getTipo().name());
            datos.put("espacio", registro.getEspacio() == null ? null : registro.getEspacio().getCodigo());
            datos.put("horaEntrada", registro.getHoraEntrada().format(FORMATO));
            datos.put("horaSalida", registro.getHoraSalida() == null ? null : registro.getHoraSalida().format(FORMATO));
            datos.put("valorPagado", registro.getValorPagado() == null ? null : registro.getValorPagado().toPlainString());

            registros().document(id).set(datos).get();
            return registro;
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Error guardando el registro en Firestore", e);
        }
    }

    private Registro convertir(DocumentSnapshot documento) {
        Registro registro = new Registro();
        registro.setId(documento.getId());
        registro.setPlaca(documento.getString("placa"));
        registro.setNombre(documento.getString("nombre"));
        registro.setTipo(TipoVehiculo.valueOf(documento.getString("tipo")));

        String codigoEspacio = documento.getString("espacio");
        if (codigoEspacio != null) {
            try {
                DocumentSnapshot espacioDoc = firestore.collection("espacios").document(codigoEspacio).get().get();
                if (espacioDoc.exists()) {
                    Espacio espacio = new Espacio();
                    espacio.setCodigo(espacioDoc.getString("codigo"));
                    espacio.setTipo(TipoVehiculo.valueOf(espacioDoc.getString("tipo")));
                    espacio.setOcupado(Boolean.TRUE.equals(espacioDoc.getBoolean("ocupado")));
                    registro.setEspacio(espacio);
                }
            } catch (InterruptedException | ExecutionException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Error leyendo el espacio del registro", e);
            }
        }

        String entrada = documento.getString("horaEntrada");
        if (entrada != null) registro.setHoraEntrada(LocalDateTime.parse(entrada, FORMATO));
        String salida = documento.getString("horaSalida");
        if (salida != null) registro.setHoraSalida(LocalDateTime.parse(salida, FORMATO));
        String valor = documento.getString("valorPagado");
        if (valor != null) registro.setValorPagado(new BigDecimal(valor));
        return registro;
    }
}
