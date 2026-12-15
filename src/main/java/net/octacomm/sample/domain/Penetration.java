package net.octacomm.sample.domain;

import lombok.Data;

@Data
public class Penetration implements Domain{
	
	private int id;
	
	private int reportIdx;
	
	private String name;
	
	private String value;
	private boolean invalidValue;

	public void setValue(String value) {
		if (value == null || value.isEmpty()) {
			this.value = value;
			return;
		}
		String normalized = value.trim();
		this.invalidValue = !normalized.matches("\\d+(\\.\\d+)?");
		this.value = this.invalidValue ? null : normalized;
	}

	public boolean hasInvalidValue() {
		return invalidValue;
	}

}
