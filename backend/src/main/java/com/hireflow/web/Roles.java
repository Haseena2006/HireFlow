package com.hireflow.web;

/** SpEL expressions for method security, kept in one place. */
public final class Roles {

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String STAFF = "hasAnyRole('ADMIN','RECRUITER')";
    public static final String INTERVIEWER = "hasRole('INTERVIEWER')";

    private Roles() { }
}
