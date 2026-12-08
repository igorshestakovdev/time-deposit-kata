package org.ikigaidigital.perf;

final class PerfConfig {

    static final String BASE_URL = System.getProperty("baseUrl", "http://localhost:8080");
    static final String VIEWER_USER = System.getProperty("viewerUser", "viewer");
    static final String VIEWER_PASSWORD = System.getProperty("viewerPassword", "viewer");
    static final String OPERATOR_USER = System.getProperty("operatorUser", "operator");
    static final String OPERATOR_PASSWORD = System.getProperty("operatorPassword", "operator");

    private PerfConfig() {
    }
}
