package com.travel.invoicing.entity;

import com.travel.invoicing.model.TransactionType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores {@link TransactionType} as its wire value ({@code flight}, …), matching the CHECKs. */
@Converter(autoApply = true)
public class TransactionTypeConverter implements AttributeConverter<TransactionType, String> {

  @Override
  public String convertToDatabaseColumn(TransactionType type) {
    return type == null ? null : type.value();
  }

  @Override
  public TransactionType convertToEntityAttribute(String value) {
    return value == null ? null : TransactionType.fromValue(value);
  }
}
