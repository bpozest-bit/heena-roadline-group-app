const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_mahendra";
const OTHER_ADMIN_UID = "admin_other";
const DRIVER_UID = "driver_ramesh";
const DRIVER_EMAIL = "ramesh.driver@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowMinus(ms = 2000) {
  return new Date(Date.now() - ms);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedAdminWorkspace(adminUid = ADMIN_UID) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = nowMinus(10000);
    await db.collection("workspaces").doc(adminUid).set({
      adminUid,
      adminName: "Mahendra Patel",
      adminEmail: "bpozest@gmail.com",
      businessGroupName: "Heena Roadline Group",
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const ts = nowMinus();
  await assertFails(db.collection("workspaces").doc(ADMIN_UID).get());
  await assertFails(db.collection("workspaces").doc(ADMIN_UID).collection("bookings").get());
  await assertFails(db.collection("driverTrips").get());
  await assertFails(db.collection("tripAttachments").get());
  await assertFails(
    db.collection("workspaces").doc(ADMIN_UID).set({
      adminUid: ADMIN_UID,
      adminName: "Mahendra Patel",
      adminEmail: "bpozest@gmail.com",
      businessGroupName: "Heena Roadline Group",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Admin workspace, companyConfigs, vehicles, drivers, attendance, and parties CRUD match Kotlin payloads", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "bpozest@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = nowMinus(5000);

  // Create workspace (no @DocumentId id key)
  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).set({
      adminUid: ADMIN_UID,
      adminName: "Mahendra Patel",
      adminEmail: "bpozest@gmail.com",
      businessGroupName: "Heena Roadline Group",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create companyConfig
  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("companyConfigs").doc("HEENA_ROADWAYS").set({
      companyId: "HEENA_ROADWAYS",
      title: "HEENA ROADWAYS",
      invoiceLabel: "INVOICE",
      topBannerText: "|| Shree Ganeshay Namah ||",
      address: "Makan No. 361, Block 12, Vibhag 1A, Krishnadham Awash Society, Vejalpur, Ahmedabad.",
      phoneLine: "Mo. 93281 95924, 93160 53569",
      signatureName: "For, HEENA ROADWAYS",
      gstin: "24ABCDE1234F1Z5",
      nextInvoiceNumber: 1,
      bankName: "SBI",
      accountHolder: "HEENA ROADWAYS",
      accountNumber: "1234567890",
      ifscCode: "SBIN0001234",
      branchName: "Vejalpur",
      upiId: "heena@sbi",
      upiQrBase64: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject @DocumentId "id" key injection
  await assertFails(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("vehicles").doc("v_bad").set({
      id: "v_bad",
      vehicleNumber: "GJ01AA1111",
      category: "4-Wheeler (Tempo / Pickup)",
      companyId: "HEENA_ROADWAYS",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create & update vehicle
  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("vehicles").doc("v1").set({
      vehicleNumber: "GJ01AB1234",
      category: "4-Wheeler (Tempo / Pickup)",
      companyId: "HEENA_ROADWAYS",
      defaultDriverId: "d1",
      defaultDriverName: "Ramesh Bhai",
      status: "ACTIVE",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("vehicles").doc("v1").update({
      vehicleNumber: "GJ01AB1234",
      category: "4-Wheeler (Tempo / Pickup)",
      companyId: "HEENA_ROADWAYS",
      defaultDriverId: "d1",
      defaultDriverName: "Ramesh Bhai",
      status: "MAINTENANCE",
      notes: "Service",
      updatedAt: nowMinus(1000),
    })
  );

  // Create Driver & Attendance
  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("drivers").doc("d1").set({
      name: "Ramesh Bhai",
      phone: "9876543210",
      email: DRIVER_EMAIL,
      companyId: "HEENA_ROADWAYS",
      defaultVehicleId: "v1",
      defaultVehicleNumber: "GJ01AB1234",
      dailyWagePaise: 60000,
      perTripCommissionPaise: 10000,
      active: true,
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("driverAttendance").doc("2026-12-16_d1").set({
      driverId: "d1",
      driverName: "Ramesh Bhai",
      companyId: "HEENA_ROADWAYS",
      attendanceDate: "2026-12-16",
      status: "PRESENT",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create Party
  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("parties").doc("p1").set({
      name: "Patel Traders",
      businessArea: "Kalupur Market",
      address: "Shop 12, Kalupur, Ahmedabad",
      phone: "9825012345",
      gstNumber: "24AABCP1234C1Z1",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Admin bookings, invoices, payments, and future timestamp rejection", async () => {
  await seedAdminWorkspace();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const ts = nowMinus(5000);

  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("bookings").doc("b1").set({
      companyId: "MAMTA_PATIDAR",
      bookingDate: "2026-12-16",
      bookingTime: "10:30 AM",
      partyId: "p1",
      partyName: "Patel Traders",
      partyPhone: "9825012345",
      pickupLocation: "Naroda GIDC",
      dropLocation: "Sanand GIDC",
      materialType: "Hardware Boxes",
      labourIncluded: true,
      labourCount: 2,
      labourChargePaise: 40000,
      vehicleId: "v1",
      vehicleNumber: "GJ01AB1234",
      vehicleCategory: "Big Eicher 6-Wheeler",
      driverId: "d1",
      driverName: "Ramesh Bhai",
      driverPhone: "9876543210",
      driverEmail: DRIVER_EMAIL,
      feraCount: 1,
      farePaise: 250000,
      tollPermitPaise: 15000,
      eWayBillNumber: "EWB1122334455",
      challanNumber: "CH-908",
      gstPercent: 5,
      tripType: "TRANSPORT",
      status: "PENDING",
      invoiceId: "",
      dispatchedTripId: "",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("bookings").doc("b_future").set({
      companyId: "HEENA_ROADWAYS",
      bookingDate: "2026-12-16",
      bookingTime: "11:00 AM",
      partyName: "Patel Traders",
      pickupLocation: "A",
      dropLocation: "B",
      labourIncluded: false,
      labourCount: 0,
      labourChargePaise: 0,
      feraCount: 1,
      farePaise: 100000,
      tripType: "TRANSPORT",
      status: "PENDING",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Invoice + Payment
  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("invoices").doc("inv1").set({
      invoiceNumber: 1,
      invoiceNumberFormatted: "001",
      companyId: "MAMTA_PATIDAR",
      companyTitle: "MAMTA PATIDAR",
      companyAddress: "Vejalpur, Ahmedabad",
      companyPhone: "M. +91 9328195924",
      companySignature: "For, MAMTA PATIDAR",
      invoiceDate: "2026-12-16",
      partyId: "p1",
      partyName: "Patel Traders",
      partyAddress: "Kalupur",
      partyPhone: "9825012345",
      showTaxAndCompliance: true,
      gstin: "",
      partyGstin: "24AABCP1234C1Z1",
      eWayBillSummary: "EWB1122334455",
      challanSummary: "CH-908",
      tollPermitPaise: 15000,
      gstPercent: 5,
      gstAmountPaise: 15250,
      subtotalPaise: 290000,
      totalPaise: 320250,
      paidPaise: 0,
      amountInWords: "Rupees Three Thousand Two Hundred Two and Fifty Paise Only",
      status: "UNPAID",
      rows: [
        {
          srNo: 1,
          particulars: "Naroda GIDC to Sanand GIDC",
          fera: 1,
          date: "2026-12-16",
          amountPaise: 290000,
          bookingId: "b1",
        },
      ],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("workspaces").doc(ADMIN_UID).collection("payments").doc("pay1").set({
      partyId: "p1",
      partyName: "Patel Traders",
      invoiceId: "inv1",
      companyId: "MAMTA_PATIDAR",
      amountPaise: 200000,
      paymentDate: "2026-12-16",
      mode: "UPI",
      referenceNote: "UTR123",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Cross-admin isolation & driver isolation from financial collections", async () => {
  await seedAdminWorkspace(ADMIN_UID);
  const otherDb = testEnv.authenticatedContext(OTHER_ADMIN_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID, {
    email: DRIVER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(otherDb.collection("workspaces").doc(ADMIN_UID).get());
  await assertFails(otherDb.collection("workspaces").doc(ADMIN_UID).collection("bookings").get());
  await assertFails(driverDb.collection("workspaces").doc(ADMIN_UID).collection("bookings").get());
  await assertFails(driverDb.collection("workspaces").doc(ADMIN_UID).collection("parties").get());
  await assertFails(driverDb.collection("workspaces").doc(ADMIN_UID).collection("invoices").get());
  await assertFails(driverDb.collection("workspaces").doc(ADMIN_UID).collection("payments").get());
});

test("Driver trip workflow, restricted updates, query alignment, and POD attachment upload", async () => {
  await seedAdminWorkspace(ADMIN_UID);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID, {
    email: DRIVER_EMAIL,
    email_verified: true,
  }).firestore();
  const otherDriverDb = testEnv.authenticatedContext("driver_other", {
    email: "other.driver@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = nowMinus(5000);

  // Admin dispatches trip
  await assertSucceeds(
    adminDb.collection("driverTrips").doc("b1").set({
      adminUid: ADMIN_UID,
      bookingId: "b1",
      companyId: "HEENA_ROADWAYS",
      companyName: "Heena Roadways",
      driverId: "d1",
      driverName: "Ramesh Bhai",
      driverPhone: "9876543210",
      driverEmail: DRIVER_EMAIL,
      driverUid: "",
      tripDate: "2026-12-16",
      tripTime: "09:00 AM",
      pickupLocation: "Kalupur",
      dropLocation: "Changodar",
      partyName: "Patel Traders",
      partyPhone: "9825012345",
      vehicleNumber: "GJ01AB1234",
      vehicleCategory: "4-Wheeler (Tempo / Pickup)",
      materialType: "Pipes",
      eWayBillNumber: "EWB99",
      challanNumber: "CH-10",
      tripType: "TRANSPORT",
      labourIncluded: true,
      labourCount: 2,
      feraCount: 1,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Exact repository queries succeed for assigned driver & admin, unfiltered fails
  await assertSucceeds(driverDb.collection("driverTrips").where("driverEmail", "==", DRIVER_EMAIL).get());
  await assertSucceeds(adminDb.collection("driverTrips").where("adminUid", "==", ADMIN_UID).get());
  await assertFails(driverDb.collection("driverTrips").get());
  await assertFails(otherDriverDb.collection("driverTrips").doc("b1").get());

  // Driver transitions PENDING -> STARTED -> COMPLETED
  await assertSucceeds(
    driverDb.collection("driverTrips").doc("b1").update({
      status: "STARTED",
      driverUid: DRIVER_UID,
      updatedAt: nowMinus(1000),
    })
  );

  // Driver CANNOT tamper with pickupLocation or skip backwards
  await assertFails(
    driverDb.collection("driverTrips").doc("b1").update({
      pickupLocation: "Hacked",
      updatedAt: nowMinus(500),
    })
  );

  // Driver uploads POD photo linked to trip
  await assertSucceeds(
    driverDb.collection("tripAttachments").doc("att1").set({
      adminUid: ADMIN_UID,
      tripId: "b1",
      bookingId: "b1",
      partyId: "",
      partyName: "Patel Traders",
      driverEmail: DRIVER_EMAIL,
      driverUid: DRIVER_UID,
      companyId: "HEENA_ROADWAYS",
      category: "POD",
      caption: "Signed parchi",
      amountPaise: 0,
      imageBase64: "/9j/4AAQSkZJRgABAQAAAQABAAD/2w==",
      uploadedByRole: "DRIVER",
      uploadedByUid: DRIVER_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Driver completes trip
  await assertSucceeds(
    driverDb.collection("driverTrips").doc("b1").update({
      status: "COMPLETED",
      driverUid: DRIVER_UID,
      updatedAt: nowMinus(200),
    })
  );

  // Unassigned driver cannot attach to trip
  await assertFails(
    otherDriverDb.collection("tripAttachments").doc("att_bad").set({
      adminUid: ADMIN_UID,
      tripId: "b1",
      bookingId: "b1",
      partyId: "",
      partyName: "Patel Traders",
      driverEmail: "other.driver@gmail.com",
      driverUid: "driver_other",
      companyId: "HEENA_ROADWAYS",
      category: "POD",
      caption: "Fake",
      amountPaise: 0,
      imageBase64: "/9j/4AAQSkZJRgABAQAAAQABAAD/2w==",
      uploadedByRole: "DRIVER",
      uploadedByUid: "driver_other",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Query alignment for attachments
  await assertSucceeds(adminDb.collection("tripAttachments").where("adminUid", "==", ADMIN_UID).get());
  await assertSucceeds(driverDb.collection("tripAttachments").where("driverEmail", "==", DRIVER_EMAIL).get());
  await assertFails(driverDb.collection("tripAttachments").get());
});

test("Mobile Phone OTP authenticated driver can view trips, update status, upload POD, and cannot read financials", async () => {
  await seedAdminWorkspace(ADMIN_UID);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const driverPhone = "+919876543210";
  const phoneDriverUid = "phone_driver_suresh";
  const phoneDriverDb = testEnv.authenticatedContext(phoneDriverUid, {
    phone_number: driverPhone,
  }).firestore();
  const otherPhoneDriverDb = testEnv.authenticatedContext("phone_driver_other", {
    phone_number: "+919999900000",
  }).firestore();
  const ts = nowMinus(5000);

  await assertSucceeds(
    adminDb.collection("driverTrips").doc("b_phone").set({
      adminUid: ADMIN_UID,
      bookingId: "b_phone",
      companyId: "AMAR_TRAVEL",
      companyName: "Amar Travel & Tour Services",
      driverId: "d2",
      driverName: "Suresh Bhai",
      driverPhone: driverPhone,
      driverEmail: "",
      driverUid: "",
      tripDate: "2026-12-16",
      tripTime: "08:00 AM",
      pickupLocation: "Vejalpur",
      dropLocation: "Vadodara",
      partyName: "Mehta Sons",
      partyPhone: "9825099887",
      vehicleNumber: "GJ01XY7788",
      vehicleCategory: "Taxi / Car",
      materialType: "",
      eWayBillNumber: "",
      challanNumber: "",
      tripType: "OUTSTATION",
      labourIncluded: false,
      labourCount: 0,
      feraCount: 1,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Driver queries by E.164 phone_number
  await assertSucceeds(phoneDriverDb.collection("driverTrips").where("driverPhone", "==", driverPhone).get());
  await assertFails(otherPhoneDriverDb.collection("driverTrips").where("driverPhone", "==", driverPhone).get());
  await assertFails(phoneDriverDb.collection("workspaces").doc(ADMIN_UID).collection("invoices").get());

  await assertSucceeds(
    phoneDriverDb.collection("driverTrips").doc("b_phone").update({
      status: "STARTED",
      driverUid: phoneDriverUid,
      updatedAt: nowMinus(1000),
    })
  );

  await assertSucceeds(
    phoneDriverDb.collection("tripAttachments").doc("att_phone").set({
      adminUid: ADMIN_UID,
      tripId: "b_phone",
      bookingId: "b_phone",
      partyId: "",
      partyName: "Mehta Sons",
      driverEmail: "",
      driverPhone: driverPhone,
      driverUid: phoneDriverUid,
      companyId: "AMAR_TRAVEL",
      category: "TOLL",
      caption: "Expressway toll",
      amountPaise: 25000,
      imageBase64: "/9j/4AAQSkZJRgABAQAAAQABAAD/2w==",
      uploadedByRole: "DRIVER",
      uploadedByUid: phoneDriverUid,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(phoneDriverDb.collection("tripAttachments").where("driverPhone", "==", driverPhone).get());
  await assertFails(otherPhoneDriverDb.collection("tripAttachments").where("driverPhone", "==", driverPhone).get());
});

