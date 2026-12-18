package tn.iit.onlineshop.order.client;

/** Customer as returned by customer-service (its CustomerResponse). */
public record CustomerInfo(Long id, String firstName, String lastName, String email, String phone, String address) {

    public String fullName() {
        return firstName + " " + lastName;
    }
}
