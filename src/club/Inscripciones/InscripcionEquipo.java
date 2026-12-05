package club.Inscripciones;

import club.deportes.DeporteConjunto;
import club.deportes.Equipo;
import club.usuarios.Socio;

public class InscripcionEquipo {
	
	private Enum<?> posicion;
	private int numeroCamiseta;


	private Socio socio; 
	private Equipo equipo;
	
	
	public void inscribirSocio(Socio socio, Equipo equipo, Enum<?> posicion, int numeroCamiseta) {
		validarInscripcion(socio, equipo, posicion, numeroCamiseta);
		vincular(socio, equipo, posicion, numeroCamiseta);
	}

	private void vincular(Socio socio, Equipo equipo, Enum<?> posicion, int numeroCamiseta) {
		equipo.ocuparCupoEnEquipo();
		this.socio = socio;
		this.equipo = equipo;
		this.posicion = posicion;
		this.numeroCamiseta = numeroCamiseta;
		equipo.anadirInscripcion(this);
		socio.anadirInscripcion(this);
	}

	public static InscripcionEquipo restaurar(Socio socio, Equipo equipo,
			Enum<?> posicion, int numeroCamiseta) {
		if (socio == null || equipo == null || posicion == null
				|| !(equipo.getDeporte() instanceof DeporteConjunto)
				|| !((DeporteConjunto) equipo.getDeporte()).getPosiciones().contains(posicion)) {
			throw new IllegalArgumentException("Los datos de la inscripción no son válidos");
		}
		validarNumeroCamiseta(numeroCamiseta);
		InscripcionEquipo inscripcion = new InscripcionEquipo();
		inscripcion.vincular(socio, equipo, posicion, numeroCamiseta);
		return inscripcion;
	}
	
	private void validarInscripcion(Socio socio, Equipo equipo, Enum<?> posicion, int numeroCamiseta) {
		if (this.equipo != null) {
			throw new IllegalStateException("Esta inscripción ya está registrada");
		}
		if (socio == null || equipo == null || !(equipo.getDeporte() instanceof DeporteConjunto)) {
			throw new IllegalArgumentException("Se requiere un socio y un equipo de deporte de conjunto");
		}
		validarNumeroCamiseta(numeroCamiseta);
		if (!Equipo.getEquiposDisponibles().containsValue(equipo)) {
			throw new IllegalStateException("El equipo no está disponible");
		}
		if (!equipo.isActivo()) {
			throw new IllegalStateException("El equipo está inactivo");
		}
		if (equipo.getCuposDisponibles() <= 0) {
			throw new IllegalStateException("El equipo no tiene cupos disponibles");
		}
		if (socio.getFechaNacimiento() == null
				|| !equipo.getCategoria().admiteEdad(socio.getFechaNacimiento())) {
			throw new IllegalArgumentException("El socio no cumple los requisitos de edad");
		}
		DeporteConjunto deporte = (DeporteConjunto) equipo.getDeporte();
		if (posicion == null || !deporte.getPosiciones().contains(posicion)) {
			throw new IllegalArgumentException("La posición no pertenece al deporte seleccionado");
		}
		for (InscripcionEquipo inscripcion : socio.getInscripciones()) {
			if (inscripcion.equipo == equipo) {
				throw new IllegalStateException("El socio ya pertenece a este equipo");
			}
			if (inscripcion.equipo.getDeporte().getClass().equals(equipo.getDeporte().getClass())) {
				throw new IllegalStateException("El socio ya pertenece a otro equipo del mismo deporte");
			}
		}
		for (InscripcionEquipo inscripcion : equipo.getNomina()) {
			if (inscripcion.numeroCamiseta == numeroCamiseta) {
				throw new IllegalArgumentException("El número de camiseta ya está en uso");
			}
		}
	}

	private static void validarNumeroCamiseta(int numeroCamiseta) {
		if (numeroCamiseta < 0) {
			throw new IllegalArgumentException("El número de camiseta no es válido");
		}
	}

	// Cambia la camiseta sin repetir numeros dentro del equipo
	public void actualizarNumeroCamiseta(int numeroCamiseta) {
		validarNumeroCamiseta(numeroCamiseta);
		if (equipo == null) {
			throw new IllegalArgumentException("El número de camiseta no es válido");
		}
		for (InscripcionEquipo inscripcion : equipo.getNomina()) {
			if (inscripcion != this && inscripcion.numeroCamiseta == numeroCamiseta) {
				throw new IllegalArgumentException("El número de camiseta ya está en uso");
			}
		}
		this.numeroCamiseta = numeroCamiseta;
	}

	// Cambia la posicion por una admitida en el deporte
	public void actualizarPosicion(Enum<?> posicion) {
		if (equipo == null || posicion == null
				|| !((DeporteConjunto) equipo.getDeporte()).getPosiciones().contains(posicion)) {
			throw new IllegalArgumentException("La posición no pertenece al deporte seleccionado");
		}
		this.posicion = posicion;
	}

	public Enum<?> getPosicion() {
		return posicion;
	}

	public int getNumeroCamiseta() {
		return numeroCamiseta;
	}

	public Socio getSocio() {
		return socio;
	}

	public Equipo getEquipo() {
		return equipo;
	}
}
