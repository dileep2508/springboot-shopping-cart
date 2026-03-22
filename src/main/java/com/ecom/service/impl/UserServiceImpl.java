package com.ecom.service.impl;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;
import org.springframework.web.multipart.MultipartFile;

import com.ecom.model.UserDetls;
import com.ecom.repository.UserRepository;
import com.ecom.service.UserService;
import com.ecom.util.AppConstant;

@Service
public class UserServiceImpl implements UserService {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Override
	public UserDetls saveUser(UserDetls user) {
		user.setRole("ROLE_USER");
		user.setIsEnable(true);
		user.setAccountNonLocked(true);
		user.setFailedAttempt(0);
		String encodePassword = passwordEncoder.encode(user.getPassword());
		user.setPassword(encodePassword);
		UserDetls saveUser = userRepository.save(user);
		return saveUser;
	}

	@Override
	public UserDetls getUserByEmail(String email) {

		return userRepository.findByEmail(email);
	}

	@Override
	public List<UserDetls> getUsers(String role) {
		return userRepository.findByRole(role);

	}

	@Override
	public Boolean updateAccountStatus(Integer id, Boolean status) {

		Optional<UserDetls> findByUser = userRepository.findById(id);
		if (findByUser.isPresent()) {
			UserDetls userDetls = findByUser.get();
			userDetls.setIsEnable(status);
			userRepository.save(userDetls);
			return true;
		}
		return false;
	}

	@Override
	public void increaseFailedAttempt(UserDetls user) {
		int attempt = user.getFailedAttempt() + 1;
		user.setFailedAttempt(attempt);
		userRepository.save(user);
	}

	@Override
	public void userAccountLock(UserDetls user) {
		user.setAccountNonLocked(false);
		user.setLockTime(new Date());
		userRepository.save(user);

	}

	@Override
	public boolean unlockAccountTimeExpired(UserDetls user) {
		long lockTime = user.getLockTime().getTime();
		long unlockTime = lockTime + AppConstant.UNLOCK_DURATION_TIME;

		long currentTime = System.currentTimeMillis();

		if (unlockTime < currentTime) {
			user.setAccountNonLocked(true);
			user.setFailedAttempt(0);
			user.setLockTime(null);
			userRepository.save(user);

			return true;
		}

		return false;
	}

	@Override
	public void resetAttempt(int userId) {

	}

	@Override
	public void updateUserResetToken(String email, String resetToken) {
		UserDetls findByEmail = userRepository.findByEmail(email);
		findByEmail.setResetToken(resetToken);
		userRepository.save(findByEmail);

	}

	@Override
	public UserDetls getUserByToken(String token) {
		return userRepository.findByResetToken(token);

	}

	@Override
	public UserDetls updateUser(UserDetls user) {

		return userRepository.save(user);

	}

	@Override
	public UserDetls updateUserProfile(UserDetls user, MultipartFile img) {

		UserDetls dbUser = userRepository.findById(user.getId()).get();

		if (!img.isEmpty()) {
			dbUser.setProfileImage(img.getOriginalFilename());
		}

		if (!ObjectUtils.isEmpty(dbUser)) {
			dbUser.setName(user.getName());
			;
			dbUser.setMobileNumber(user.getMobileNumber());
			;
			dbUser.setAddress(user.getAddress());
			dbUser.setCity(user.getCity());
			dbUser.setState(user.getState());
			dbUser.setPincode(user.getPincode());
			dbUser = userRepository.save(dbUser);
		}
		try {
			if (!img.isEmpty()) {
				File saveFile = new ClassPathResource("static/img/profile_img").getFile();

				Path path = Paths.get(saveFile.getAbsolutePath() + File.separator + img.getOriginalFilename());

				Files.copy(img.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return dbUser;
	}

	@Override
	public UserDetls saveAdmin(UserDetls user) {
		user.setRole("ROLE_ADMIN");
		user.setIsEnable(true);
		user.setAccountNonLocked(true);
		user.setFailedAttempt(0);
		String encodePassword = passwordEncoder.encode(user.getPassword());
		user.setPassword(encodePassword);
		UserDetls saveUser = userRepository.save(user);
		return saveUser;

	}

	@Override
	public Boolean existsEmail(String email) {

		return userRepository.existsByEmail(email);
	}

}
