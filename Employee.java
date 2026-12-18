package com.ImmutableExample;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * IMMUTABLE CLASS - interview example.
 *
 * An Employee object cannot be changed after construction:
 *  - the class is final, so a subclass cannot add mutability;
 *  - all fields are private and final;
 *  - there are no setters;
 *  - constructor arguments are defensively copied;
 *  - mutable objects are never exposed directly by getters.
 *
 * Important distinction:
 * String, Integer, etc. are immutable value objects. Address, List and Map
 * are mutable in this example, so they need defensive-copy protection.
 */
public final class Employee {

    private final String empName;
    private final int age;

    // Address is mutable (it has setters), so do not store the caller's instance.
    private final Address address;

    // A mutable nested collection: both the List and each Address need copying.
    private final List<Address> previousAddresses;

    // List and Map are mutable containers. Their contents here are Strings,
    // which are immutable, but the containers themselves still need protection.
    private final List<String> phoneNumbers;
    private final Map<String, String> metadata;

    public Employee(String empName,
                    int age,
                    Address address,
                    List<Address> previousAddresses,
                    List<String> phoneNumbers,
                    Map<String, String> metadata) {

        // Validate constructor input so an invalid object is never created.
        this.empName = Objects.requireNonNull(empName, "empName cannot be null");
        if (age < 0) {
            throw new IllegalArgumentException("age cannot be negative");
        }
        this.age = age;

        Objects.requireNonNull(address, "address cannot be null");
        Objects.requireNonNull(previousAddresses, "previousAddresses cannot be null");
        Objects.requireNonNull(phoneNumbers, "phoneNumbers cannot be null");
        Objects.requireNonNull(metadata, "metadata cannot be null");

        /*
         * DEFENSIVE COPY ON INPUT:
         *
         * Do not do: this.address = address;
         * If we did, the caller could later call address.setCity(...) and
         * change the state observed by this Employee.
         *
         * Create a separate Address object instead. We do not need clone()
         * here: copying the fields into a new object is simpler and explicit.
         */
        this.address = new Address(address.getStreet(), address.getCity());

        /*
         * DEEP DEFENSIVE COPY ON INPUT (List<Address>):
         * Copying only the list is not enough because Address is mutable.
         * We must create a new Address for every element as well.
         */
        List<Address> addressCopies = new ArrayList<>();
        for (Address item : previousAddresses) {
            Objects.requireNonNull(item, "previousAddresses cannot contain null");
            addressCopies.add(new Address(item.getStreet(), item.getCity()));
        }
        this.previousAddresses = List.copyOf(addressCopies);

        /*
         * Copy the containers so later changes to the caller's original
         * List/Map do not affect this Employee.
         *
         * List.copyOf and Map.copyOf create separate, unmodifiable snapshots.
         * This prevents caller changes to the original containers and blocks
         * mutation through the references returned by the getters.
         *
         * This is a sufficient deep copy for this example because every
         * element/key/value is a String (String is immutable). If the list
         * contained mutable objects, each element would also need copying.
         */
        // List.copyOf (Java 10+) creates a separate, unmodifiable snapshot.
        // It rejects null elements and is safe here because String is immutable.
        this.phoneNumbers = List.copyOf(phoneNumbers);
        this.metadata = Map.copyOf(metadata);
    }

    // Safe: String is immutable.
    public String getEmpName() {
        return empName;
    }

    // Safe: int is a primitive value.
    public int getAge() {
        return age;
    }

    /*
     * DEFENSIVE COPY ON OUTPUT:
     *
     * Never return the internal Address reference. Address has setters.
     * Returning a fresh object means a caller can mutate that copy without
     * changing the Address held by this Employee.
     */
    public Address getAddress() {
        return new Address(address.getStreet(), address.getCity());
    }

    /*
     * Return the immutable internal list safely. It is unmodifiable, and its
     * elements are immutable Strings. A caller attempting add/remove gets
     * UnsupportedOperationException.
     */
    public List<String> getPhoneNumbers() {
        return phoneNumbers;
    }

    /*
     * DEEP DEFENSIVE COPY ON OUTPUT:
     * Return a new list containing fresh Address objects. The unmodifiable
     * wrapper blocks add/remove, while fresh elements block setCity/setStreet
     * from changing Employee's internal Address objects.
     */
    public List<Address> getPreviousAddresses() {
        List<Address> copies = new ArrayList<>();
        for (Address item : previousAddresses) {
            copies.add(new Address(item.getStreet(), item.getCity()));
        }
        return List.copyOf(copies);
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }

    /*
     * This class deliberately does not expose setters or clone().
     * Immutability is achieved through construction + defensive copies,
     * not by implementing Cloneable.
     */
    @Override
    public String toString() {
        return "Employee{" +
                "empName='" + empName + '\'' +
                ", age=" + age +
                ", address=" + address +
                ", previousAddresses=" + previousAddresses +
                ", phoneNumbers=" + phoneNumbers +
                ", metadata=" + metadata +
                '}';
    }

    public static void main(String[] args) {
        // The caller owns these mutable objects.
        Address inputAddress = new Address("Street 1", "City X");
        List<Address> inputPreviousAddresses = new ArrayList<>();
        Address previous1 = new Address("Old Street 1", "Pune");
        Address previous2 = new Address("Old Street 2", "Delhi");
        inputPreviousAddresses.add(previous1);
        inputPreviousAddresses.add(previous2);

        List<String> inputPhones = new ArrayList<>();
        inputPhones.add("123456");
        inputPhones.add("456789");

        Map<String, String> inputMetadata = new HashMap<>();
        inputMetadata.put("hobby", "Watching Movies");

        Employee employee = new Employee(
                "John", 23, inputAddress, inputPreviousAddresses, inputPhones, inputMetadata
        );

        System.out.println("Initial employee: " + employee);

        // INTERVIEW TEST 1: mutate constructor inputs after construction.
        inputAddress.setCity("Changed City");
        inputPreviousAddresses.add(new Address("New Street", "Chennai"));
        previous1.setCity("Changed Pune");
        inputPhones.add("999999");
        inputMetadata.put("skill", "Java");

        // Employee must remain unchanged because constructor made deep copies.
        System.out.println("After changing constructor inputs: " + employee);

        // INTERVIEW TEST 2: mutate an Address inside the getter's returned list.
        List<Address> returnedPreviousAddresses = employee.getPreviousAddresses();
        returnedPreviousAddresses.get(0).setCity("Hacked City");
        System.out.println("After changing nested Address from getter: " + employee);

        // The returned list itself is also unmodifiable.
        try {
            returnedPreviousAddresses.add(new Address("Another Street", "Jaipur"));
        } catch (UnsupportedOperationException expected) {
            System.out.println("Previous-address list is unmodifiable");
        }

        // INTERVIEW TEST 3: mutate an object returned by a getter.
        Address addressCopy = employee.getAddress();
        addressCopy.setStreet("Hacked Street");

        // Employee must remain unchanged because getter returned a copy.
        System.out.println("After changing getter Address: " + employee);

        // INTERVIEW TEST 4: try to mutate returned collections.
        try {
            employee.getPhoneNumbers().add("111111");
        } catch (UnsupportedOperationException expected) {
            System.out.println("Phone list is unmodifiable");
        }

        try {
            employee.getMetadata().put("role", "Admin");
        } catch (UnsupportedOperationException expected) {
            System.out.println("Metadata map is unmodifiable");
        }

        System.out.println("Final employee: " + employee);
    }
}

/*
 * COMPLEX INTERVIEW QUESTIONS
 *
 * Q1. Is making a class final enough to make it immutable?
 * A. No. A final class only prevents subclassing. Mutable fields can still
 *    be changed through setters, leaked references, or mutable constructor
 *    arguments. You need all the protections used above.
 *
 * Q2. Why copy in BOTH constructor and getter?
 * A. Constructor copying protects against the caller changing the original
 *    object after construction (defensive copy on input). Getter copying
 *    protects against the caller changing the object's internal state
 *    through a returned reference (defensive copy on output).
 *
 * Q3. Is this a shallow copy or deep copy?
 * A. Copying the List/Map containers is shallow at the element level.
 *    It is sufficient here because String elements are immutable. Address
 *    is copied into a new Address object. If a collection contained mutable
 *    Employee/Address objects, each element would need its own defensive
 *    copy too. "Deep copy" must account for the whole reachable object graph.
 *
 * Q4. Why not just use Collections.unmodifiableList(originalList)?
 * A. List.copyOf(input) is a concise alternative (Java 10+). It creates an
 *    unmodifiable snapshot, so later changes to input are not reflected.
 *    It also rejects null elements. It is shallow: mutable elements would
 *    still need defensive copies.
 *
 * Q5. Why not return new ArrayList<>(phoneNumbers) from the getter?
 * A. That is also safe: it returns a separate mutable copy, so mutations do
 *    not affect Employee. This example returns an unmodifiable internal
 *    copy instead, preventing callers from accidentally modifying their
 *    view. Both approaches preserve Employee's immutability.
 *
 * Q6. Does final mean the object is immutable?
 * A. No. final on a reference prevents reassignment of the reference; it
 *    does not prevent mutation of the object it points to. A final List can
 *    still be changed with add() unless it is protected.
 *
 * Q7. Is an immutable object automatically thread-safe?
 * A. Properly constructed immutable objects are naturally safe to share
 *    between threads because their observable state cannot change. The
 *    final fields also receive Java Memory Model initialization guarantees,
 *    provided 'this' does not escape during construction.
 *
 * Q8. What if Address itself were immutable?
 * A. Then Employee could safely store and return the same Address reference.
 *    For example, make Address final, its fields private final, remove
 *    setters, and ensure its own fields are immutable/defensively copied.
 *
 * Q9. Why avoid Cloneable here?
 * A. Cloneable's Object.clone() is shallow by default and its API is awkward.
 *    Explicit copy constructors or factory methods make the copy behavior
 *    clear. Immutability does not require Cloneable.
 *
 * Q10. Can a class with a mutable field still be immutable?
 * A. Yes, if that mutable field is never exposed and is never mutated after
 *    construction. The class must preserve an unchanging observable state.
 *
 * Q11. What is the difference between an unmodifiable collection and an
 *     immutable collection?
 * A. An unmodifiable collection rejects mutation through that reference.
 *    Some unmodifiable wrappers are only views and may reflect changes made
 *    through another reference. List.copyOf creates an unmodifiable snapshot
 *    instead. But it is still shallow: elements must also be immutable or
 *    defensively copied for deep immutability.
 *
 * Q12. How would you make this class support a mutable nested object such
 *     as List<Address>?
 * A. This class demonstrates it with previousAddresses. On input, create a
 *    new list and a new Address for every element. On output, create fresh
 *    Address copies again and return an unmodifiable list. Copying only the
 *    list is not enough because callers could still mutate an Address element.
 *
 * Q13. Why are immutable objects useful?
 * A. They are easier to reason about, safe to share, reduce accidental
 *    state changes, work well as map keys when equals/hashCode are stable,
 *    and simplify concurrent code. They may require extra allocations for
 *    defensive copies, which is a trade-off.
 *
 * Q14. What is the key rule to remember?
 * A. Never let a mutable reference cross the class boundary unless you
 *    defensively copy it. Protect both directions: constructor input and
 *    getter output.
 */
