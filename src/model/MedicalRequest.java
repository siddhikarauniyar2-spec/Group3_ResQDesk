package model;

public class MedicalRequest extends AidRequest {

    @Override
    public String getRequestCategory() {
        return "Medical Request";
    }
}
