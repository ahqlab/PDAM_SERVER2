package net.octacomm.sample.domain;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class Penetration implements Domain{
	
	private int id;
	
	private int reportIdx;
	
	private String name;
	
	private String value;
	private boolean invalidValue;

	public void setValue(String value) {
		if (value == null || value.trim().isEmpty()) {
			this.value = null;
			this.invalidValue = false;
			return;
		}

		String normalized = value.trim();

		if (normalized.startsWith(".")) {
			normalized = "0" + normalized;
		}
		if (normalized.endsWith(".")) {
			normalized = normalized + "0";
		}

		this.invalidValue = !normalized.matches("\\d+(\\.\\d+)?");
		if (this.invalidValue) {
			this.value = null;
			return;
		}

		if (new BigDecimal(normalized).compareTo(BigDecimal.ZERO) == 0) {
			this.value = null;
			this.invalidValue = false;
			return;
		}

		this.value = normalized;
	}

	public boolean hasInvalidValue() {
		return invalidValue;
	}

}
