package edu.bluemoon.apartments.service;

import java.util.List;
import java.util.Optional;

import edu.bluemoon.apartments.data.Announcement;
import edu.bluemoon.apartments.data.AnnouncementDao;
import edu.bluemoon.apartments.data.Apartment;
import edu.bluemoon.apartments.data.ApartmentDao;
import edu.bluemoon.apartments.data.ApartmentSummary;
import edu.bluemoon.apartments.data.ResidentNotification;
import edu.bluemoon.apartments.data.ResidentNotificationDao;
import edu.bluemoon.apartments.data.CommunityNews;
import edu.bluemoon.apartments.data.CommunityNewsDao;
import edu.bluemoon.apartments.data.Lease;
import edu.bluemoon.apartments.data.LeaseDao;
import edu.bluemoon.apartments.data.MaintenanceRequest;
import edu.bluemoon.apartments.data.MaintenanceRequestDao;
import edu.bluemoon.apartments.data.Payment;
import edu.bluemoon.apartments.data.PaymentDao;
import edu.bluemoon.apartments.data.ResidentPet;
import edu.bluemoon.apartments.data.ResidentPetDao;
import edu.bluemoon.apartments.data.ResidentProfile;
import edu.bluemoon.apartments.data.ResidentProfileDao;
import edu.bluemoon.apartments.data.ResidentVehicle;
import edu.bluemoon.apartments.data.ResidentVehicleDao;
import org.springframework.stereotype.Service;
import edu.bluemoon.apartments.data.ResidentLoginEvent;
import edu.bluemoon.apartments.data.ResidentLoginEventDao;

@Service
public class HomeService {
    private final ApartmentDao apartmentDao;
    private final AnnouncementDao announcementDao;
    private final LeaseDao leaseDao;
    private final ResidentLoginEventDao residentLoginEventDao;
    private final CommunityNewsDao communityNewsDao;
    private final PaymentDao paymentDao;
    private final MaintenanceRequestDao maintenanceRequestDao;
    private final ResidentNotificationDao residentNotificationDao;
    private final ResidentPetDao residentPetDao;
    private final ResidentProfileDao residentProfileDao;
    private final ResidentVehicleDao residentVehicleDao;

    public HomeService(
            ApartmentDao apartmentDao,
            LeaseDao leaseDao,
            PaymentDao paymentDao,
            MaintenanceRequestDao maintenanceRequestDao,
            ResidentPetDao residentPetDao,
            ResidentProfileDao residentProfileDao,
            AnnouncementDao announcementDao,
            ResidentVehicleDao residentVehicleDao,
            ResidentLoginEventDao residentLoginEventDao,
            CommunityNewsDao communityNewsDao,
            ResidentNotificationDao residentNotificationDao) {
        this.apartmentDao = apartmentDao;
        this.leaseDao = leaseDao;
        this.paymentDao = paymentDao;
        this.residentNotificationDao = residentNotificationDao;
        this.maintenanceRequestDao = maintenanceRequestDao;
        this.residentPetDao = residentPetDao;
        this.residentProfileDao = residentProfileDao;
        this.announcementDao = announcementDao;
        this.residentVehicleDao = residentVehicleDao;
        this.communityNewsDao = communityNewsDao;
        this.residentLoginEventDao = residentLoginEventDao;
    }

    public String projectName() {
        return "Blue Moon Apartments";
    }

    public List<ResidentNotification> residentNotifications(long residentId) {
        return residentNotificationDao.findForResident(residentId);
    }

    public ApartmentSummary apartmentSummary() {
        return apartmentDao.getSummary();
    }

    public List<Announcement> announcements() {
        return announcementDao.findPublished();
    }

    public List<ResidentLoginEvent> residentLoginEvents(long residentId) {
        return residentLoginEventDao.findRecentForResident(residentId);
    }

    public List<CommunityNews> communityNews() {
        return communityNewsDao.findActiveNews();
    }

    public List<Apartment> apartments() {
        return apartmentDao.findAll();
    }

    public Optional<Apartment> residentApartment(long residentId) {
        return apartmentDao.findForResident(residentId);
    }

    public Optional<Lease> activeLease(long residentId) {
        return leaseDao.findActiveForResident(residentId);
    }

    public List<Payment> residentPayments(long residentId) {
        return paymentDao.findForResident(residentId);
    }

    public List<MaintenanceRequest> residentMaintenanceRequests(long residentId) {
        return maintenanceRequestDao.findForResident(residentId);
    }

    public void submitMaintenanceRequest(
            long residentId,
            String category,
            String locationDetail,
            String description,
            String urgency) {
        maintenanceRequestDao.createForResident(
                residentId,
                category,
                locationDetail,
                description,
                urgency);
    }

    public List<ResidentPet> residentPets(long residentId) {
        return residentPetDao.findForResident(residentId);
    }

    public List<ResidentVehicle> residentVehicles(long residentId) {
        return residentVehicleDao.findForResident(residentId);
    }

    public Optional<ResidentProfile> residentProfile(long residentId) {
        return residentProfileDao.findForResident(residentId);
    }
}