package com.thosem.abiijava.dto.instructor;

import jakarta.validation.constraints.*;

public class InstructorApplicationRequest {
    @NotBlank @Size(max = 100)
    private String firstName;
    @Size(max = 100)
    private String middleName;
    @NotBlank @Size(max = 100)
    private String lastName;
    @NotBlank @Email @Size(max = 254)
    private String email;
    @Pattern(regexp = "^$|^\\+[1-9]\\d{1,14}$", message = "Phone must use E.164 format, for example +27712345678.")
    private String phone;
    @NotBlank @Size(min = 50, max = 4000, message = "Bio must be between 50 and 4000 characters.")
    private String bio;
    @NotBlank @Size(max = 1000)
    private String expertise;
    @NotBlank @Size(min = 30, max = 4000, message = "Motivation must be between 30 and 4000 characters.")
    private String motivation;

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getMiddleName() { return middleName; }
    public void setMiddleName(String middleName) { this.middleName = middleName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getExpertise() { return expertise; }
    public void setExpertise(String expertise) { this.expertise = expertise; }
    public String getMotivation() { return motivation; }
    public void setMotivation(String motivation) { this.motivation = motivation; }
}
