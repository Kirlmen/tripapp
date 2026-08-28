package com.tripapp.backend.shared.constants;

public final class ResponseConstants {

	private ResponseConstants(){}

	public static final String  STATUS_201 = "201";
	public static final String  MESSAGE_201 = "Account created successfully";
	public static final String  STATUS_200 = "200";
	public static final String  MESSAGE_200 = "Request processed successfully";
	public static final String  STATUS_304 = "304";
	public static final String  MESSAGE_304 = "Data modification failed.";
	public static final String  STATUS_417 = "417";
	public static final String  STATUS_409 = "409";
	public static final String  MESSAGE_409_REGISTERED= "Conflict occurred. User already registered.";
	public static final String  MESSAGE_417_UPDATE= "Update operation failed. Please try again or contact Dev team";
	public static final String  MESSAGE_417_DELETE= "Delete operation failed. Please try again or contact Dev team";
	public static final String  STATUS_500 = "500";
	public static final String  MESSAGE_500 = "An error occurred. Please try again or contact Dev team";
}
