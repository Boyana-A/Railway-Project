package com.railway;

public final class Passenger {
    public static final int MIN_AGE = 0;
    public static final int MAX_AGE = 120;
    public static final int CHILD_UPPER_AGE_EXCLUSIVE = 14;
    public static final int STUDENT_MIN_AGE = 14;
    public static final int STUDENT_MAX_AGE = 26;

    private final int age;
    private final PassengerType type;
    private final boolean concessionVerified;

    public Passenger(int age, PassengerType type, boolean concessionVerified) {
        if (age < MIN_AGE || age > MAX_AGE || type == null) {
            throw new IllegalArgumentException("Invalid passenger details");
        }
        if (type == PassengerType.CHILD && age >= CHILD_UPPER_AGE_EXCLUSIVE) {
            throw new IllegalArgumentException("Child fares require age below 14");
        }
        if (type == PassengerType.STUDENT) {
            if (age < STUDENT_MIN_AGE || age > STUDENT_MAX_AGE) {
                throw new IllegalArgumentException("Student fares require age 14 to 26");
            }
            if (!concessionVerified) {
                throw new IllegalArgumentException("Student status must be verified");
            }
        }
        if (type == PassengerType.DISABILITY_ELIGIBLE && !concessionVerified) {
            throw new IllegalArgumentException("Concession eligibility must be verified");
        }
        this.age = age;
        this.type = type;
        this.concessionVerified = concessionVerified;
    }

    public int getAge() { return age; }
    public PassengerType getType() { return type; }
    public boolean isConcessionVerified() { return concessionVerified; }
}
