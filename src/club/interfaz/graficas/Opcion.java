package club.interfaz.graficas;

import java.util.Objects;

/** Elemento de un filtro: el texto que ve el administrador y el valor que usa la gráfica (null = "Todos"). */
final class Opcion<T> {

    final String texto;
    final T valor;

    Opcion(String texto, T valor) {
        this.texto = texto;
        this.valor = valor;
    }

    @Override
    public String toString() { return texto; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Opcion && Objects.equals(((Opcion<?>) o).valor, valor) && ((Opcion<?>) o).texto.equals(texto);
    }

    @Override
    public int hashCode() { return Objects.hash(texto, valor); }
}
