package pl.doubleByte.przelewy24.facade;

import lombok.Value;

import java.math.BigDecimal;

@Value
public class SplitPaymentDetails {
    BigDecimal vatAmount;
    String invoiceNumber;
    String nip;
    String iban;

    private SplitPaymentDetails(BigDecimal vatAmount, String invoiceNumber, String nip, String iban) {
        if (vatAmount == null) throw new IllegalArgumentException("VAT amount is required");
        if (isBlank(invoiceNumber)) throw new IllegalArgumentException("Invoice number is required");
        if (isBlank(nip)) throw new IllegalArgumentException("NIP is required");
        if (isBlank(iban)) throw new IllegalArgumentException("IBAN is required");
        this.vatAmount = vatAmount;
        this.invoiceNumber = invoiceNumber;
        this.nip = nip;
        this.iban = iban;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static VatAmountStep builder() {
        return new Builder();
    }

    public interface VatAmountStep {
        InvoiceNumberStep vatAmount(BigDecimal vatAmount);
    }

    public interface InvoiceNumberStep {
        NipStep invoiceNumber(String invoiceNumber);
    }

    public interface NipStep {
        IbanStep nip(String nip);
    }

    public interface IbanStep {
        BuildStep iban(String iban);
    }

    public interface BuildStep {
        SplitPaymentDetails build();
    }

    private static class Builder implements VatAmountStep, InvoiceNumberStep, NipStep, IbanStep, BuildStep {
        private BigDecimal vatAmount;
        private String invoiceNumber;
        private String nip;
        private String iban;

        @Override
        public InvoiceNumberStep vatAmount(BigDecimal vatAmount) {
            this.vatAmount = vatAmount;
            return this;
        }

        @Override
        public NipStep invoiceNumber(String invoiceNumber) {
            this.invoiceNumber = invoiceNumber;
            return this;
        }

        @Override
        public IbanStep nip(String nip) {
            this.nip = nip;
            return this;
        }

        @Override
        public BuildStep iban(String iban) {
            this.iban = iban;
            return this;
        }

        @Override
        public SplitPaymentDetails build() {
            return new SplitPaymentDetails(vatAmount, invoiceNumber, nip, iban);
        }
    }
}
