package com.ecom.controller;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.PathVariable;
import com.ecom.model.Category;
import com.ecom.model.Product;
import com.ecom.model.ProductOrder;
import com.ecom.model.UserDetls;
import com.ecom.service.CartService;
import com.ecom.service.CategoryService;
import com.ecom.service.OrderService;
import com.ecom.service.ProductService;
import com.ecom.service.UserService;
import com.ecom.util.CommonUtil;
import com.ecom.util.OrderStatus;

import jakarta.servlet.http.HttpSession;
import jakarta.websocket.Session;

@Controller
@RequestMapping("/admin")
public class AdminController {

	@Autowired
	private CategoryService categoryService;

	@Autowired
	private ProductService productService;

	@Autowired
	private UserService userService;

	@Autowired
	private CartService cartService;

	@Autowired
	private OrderService orderService;

	@Autowired
	private CommonUtil commonUtil;
	
	@Autowired
	private PasswordEncoder passwordEncoder;

	@ModelAttribute
	public void getUserDetails(Principal p, Model m) {
		if (p != null) {
			String email = p.getName();
			UserDetls userDetls = userService.getUserByEmail(email);
			m.addAttribute("user", userDetls);
			Integer countCart = cartService.getCountCart(userDetls.getId());
			m.addAttribute("countCart", countCart);
		}
		List<Category> allActiveCategory = categoryService.getAllActiveCategory();
		m.addAttribute("categorys", allActiveCategory);
	}

	@GetMapping
	public String index() {

		return "admin/index";
	}

	@GetMapping("/loadAddProduct")
	public String loadAddProduct(Model m) {
		List<Category> Categories = categoryService.getAllCategory();
		m.addAttribute("categories", Categories);
		return "admin/add_product";
	}

	@GetMapping("/category")
	public String category(Model m, @RequestParam(name = "pageNo", defaultValue = "0") Integer pageNo,
			@RequestParam(name = "pageSize", defaultValue = "5") Integer pageSize) {
		// m.addAttribute("categorys", categoryService.getAllCategory());
		Page<Category> page = categoryService.getAllCategorPagination(pageNo, pageSize);
		m.addAttribute("categorys", page.getContent());
		m.addAttribute("pageNo", page.getNumber());
		m.addAttribute("pageSize", pageSize);
		m.addAttribute("totalElements", page.getTotalElements());
		m.addAttribute("totalPages", page.getTotalPages());
		m.addAttribute("isFirst", page.isFirst());
		m.addAttribute("isLast", page.isLast());
		return "admin/category";
	}

	@PostMapping("/saveCategory")
	public String saveCategory(@ModelAttribute Category category, @RequestParam("file") MultipartFile file,
			RedirectAttributes redirectAttributes) {

		String imageName = file != null && !file.isEmpty() ? file.getOriginalFilename() : "default.jpg";

		category.setImageName(imageName);

		boolean existCategory = categoryService.existCategory(category.getName());

		if (existCategory) {
			redirectAttributes.addFlashAttribute("errorMsg", "Category name already exists");
		} else {

			Category savedCategory = categoryService.saveCategory(category);

			if (!ObjectUtils.isEmpty(savedCategory)) {
				redirectAttributes.addFlashAttribute("succMsg", "Saved successfully");
			} else {
				redirectAttributes.addFlashAttribute("errorMsg", "Not saved! Internal server error");
			}
		}

		return "redirect:/admin/category";
	}

	@GetMapping("/deleteCategory/{id}")
	public String deleteCategory(@PathVariable int id, HttpSession session) {

		boolean deleteCategory = categoryService.deleteCategory(id);

		if (deleteCategory) {
			session.setAttribute("succMsg", "catrgory delete success");
		} else {
			session.setAttribute("error", "something worng");
		}

		return "redirect:/admin/category";
	}

	@GetMapping("/loadEditCategory/{id}")
	public String loadEditCategory(@PathVariable int id, Model m) {
		m.addAttribute("category", categoryService.getCategoryById(id));
		return "admin/edit_category";
	}

	@PostMapping("/updateCategory")
	public String updateCategory(@ModelAttribute Category category, @RequestParam("file") MultipartFile file,
			RedirectAttributes redirectAttributes) throws IOException {

		Category oldCategory = categoryService.getCategoryById(category.getId());

		if (oldCategory != null) {

			String imageName = file.isEmpty() ? oldCategory.getImageName() : file.getOriginalFilename();

			oldCategory.setName(category.getName());
			oldCategory.setActive(category.isActive());
			oldCategory.setImageName(imageName);

			Category updateCategory = categoryService.saveCategory(oldCategory);

			if (!ObjectUtils.isEmpty(updateCategory)) {

				if (!file.isEmpty()) {
					File saveFile = new ClassPathResource("static/img").getFile();

					Path path = Paths.get(saveFile.getAbsolutePath() + File.separator + "category_img" + File.separator
							+ file.getOriginalFilename());

					Files.copy(file.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
				}

				redirectAttributes.addFlashAttribute("succMsg", "Category update success");
			} else {
				redirectAttributes.addFlashAttribute("errorMsg", "Something went wrong");
			}
		}

		return "redirect:/admin/loadEditCategory/" + category.getId();
	}

	@PostMapping("/saveProduct")
	public String saveProduct(@ModelAttribute Product product, @RequestParam("file") MultipartFile image,
			RedirectAttributes redirectAttributes) throws IOException {

		String imageName = image.isEmpty() ? "default.jpg" : image.getOriginalFilename();
		product.setImage(imageName);

		product.setDiscount(0);
		product.setDiscountPrice(product.getPrice());

		Product saveProduct = productService.saveProduct(product);

		if (!ObjectUtils.isEmpty(saveProduct)) {

			if (!image.isEmpty()) {
				File saveFile = new ClassPathResource("static/img").getFile();

				Path path = Paths.get(saveFile.getAbsolutePath() + File.separator + "product_img" + File.separator
						+ image.getOriginalFilename());

				System.out.println(path);
				Files.copy(image.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
			}

			redirectAttributes.addFlashAttribute("succMsg", "Product Saved Successfully");

		} else {

			redirectAttributes.addFlashAttribute("errorMsg", "Something went wrong!");
		}

		return "redirect:/admin/loadAddProduct";
	}

	@GetMapping("/products")
	public String loadViewProduct(Model m, @RequestParam(defaultValue = "") String ch,
			@RequestParam(name = "pageNo", defaultValue = "0") Integer pageNo,
			@RequestParam(name = "pageSize", defaultValue = "5") Integer pageSize) {

//		List<Product> products = null;
//		if (ch != null && ch.length() > 0) {
//			products = productService.searchProduct(ch);
//		} else {
//			products = productService.getAllProducts();
//		}
//		m.addAttribute("products", products);

		Page<Product> page = null;
		if (ch != null && ch.length() > 0) {
			page = productService.searchProductPagination(pageNo, pageSize, ch);
		} else {
			page = productService.getAllProductsPagination(pageNo, pageSize);
		}
		m.addAttribute("products", page.getContent());

		m.addAttribute("pageNo", page.getNumber());
		m.addAttribute("pageSize", pageSize);
		m.addAttribute("totalElements", page.getTotalElements());
		m.addAttribute("totalPages", page.getTotalPages());
		m.addAttribute("isFirst", page.isFirst());
		m.addAttribute("isLast", page.isLast());

		return "admin/products";
	}

	@GetMapping("/deleteProduct/{id}")
	public String deleteProduct(@PathVariable int id, RedirectAttributes redirectAttributes) {

		Boolean deleteProduct = productService.deleteProduct(id);

		if (deleteProduct) {
			redirectAttributes.addFlashAttribute("succMsg", "Product delete success");
		} else {
			redirectAttributes.addFlashAttribute("errorMsg", "Something went wrong");
		}

		return "redirect:/admin/products";
	}

	@GetMapping("/editProducts/{id}")
	public String editProducts(@PathVariable int id, Model m) {
		m.addAttribute("product", productService.getProductById(id));
		m.addAttribute("categories", categoryService.getAllCategory());
		return "admin/edit_product";
	}

	@PostMapping("/updateProducts")
	public String updateProducts(@ModelAttribute Product product, @RequestParam("file") MultipartFile image,
			RedirectAttributes redirectAttributes) {

		if (product.getDiscount() < 0 || product.getDiscount() > 100) {
			redirectAttributes.addFlashAttribute("errorMsg", "invalid Discount");
		} else {

			Product updateProduct = productService.updateProduct(product, image);

			if (!ObjectUtils.isEmpty(updateProduct)) {
				redirectAttributes.addFlashAttribute("succMsg", "Product update success");
			} else {
				redirectAttributes.addFlashAttribute("errorMsg", "Something wrong");
			}
		}

		return "redirect:/admin/editProducts/" + product.getId();
	}

	@GetMapping("/users")
	public String getAllUsers(Model m, @RequestParam Integer type) {
		List<UserDetls> users =null;
		if(type==1) {
			users=userService.getUsers("ROLE_USER");
		}
		else {
			users=userService.getUsers("ROLE_ADMIN");
		}
		m.addAttribute("userType",type);
		m.addAttribute("users", users);
		return "/admin/users";
	}

	@GetMapping("/updateStatus")
	public String updateUserAccountStatus(@RequestParam Boolean status, @RequestParam Integer id, @RequestParam Integer type,RedirectAttributes redirectAttributes) {

		Boolean f = userService.updateAccountStatus(id, status);
		if (f) {
			redirectAttributes.addFlashAttribute("succMsg", "Account Status Updated");
		} else {
			redirectAttributes.addFlashAttribute("errorMsg", "Something wrong on server");
		}
		return "redirect:/admin/users?type="+type;
	}

	@GetMapping("/orders")
	public String getAllOrders(Model m, @RequestParam(name = "pageNo", defaultValue = "0") Integer pageNo,
			@RequestParam(name = "pageSize", defaultValue = "5") Integer pageSize) {
//		List<ProductOrder> allOrders = orderService.getAllOrders();
//		m.addAttribute("orders", allOrders);
//		m.addAttribute("srch", false);

		Page<ProductOrder> page = orderService.getAllOrdersPagination(pageNo, pageSize);
		m.addAttribute("orders", page.getContent());
		m.addAttribute("srch", false);

		m.addAttribute("pageNo", page.getNumber());
		m.addAttribute("pageSize", pageSize);
		m.addAttribute("totalElements", page.getTotalElements());
		m.addAttribute("totalPages", page.getTotalPages());
		m.addAttribute("isFirst", page.isFirst());
		m.addAttribute("isLast", page.isLast());

		return "/admin/orders";
	}

	@PostMapping("/update-order-status")
	public String updateOrderStatus(@RequestParam Integer id, @RequestParam Integer st,
			RedirectAttributes redirectAttributes) {

		OrderStatus[] values = OrderStatus.values();
		String status = null;

		for (OrderStatus orderSt : values) {
			if (orderSt.getId().equals(st)) {
				status = orderSt.getName();
			}
		}

		ProductOrder updateorder = orderService.updateorderStatus(id, status);

		try {
			commonUtil.sendMailForProductOrder(updateorder, status);
		} catch (Exception e) {
			e.printStackTrace();
		}

		if (!ObjectUtils.isEmpty(updateorder)) {
			redirectAttributes.addFlashAttribute("succMsg", "Status Updated");
		} else {
			redirectAttributes.addFlashAttribute("errorMsg", "Status not updated");
		}

		return "redirect:/admin/orders";
	}

	@GetMapping("/search-order")
	public String searchProduct(@RequestParam String orderId, Model m,
			@RequestParam(name = "pageNo", defaultValue = "0") Integer pageNo,
			@RequestParam(name = "pageSize", defaultValue = "5") Integer pageSize) {

		if (orderId != null && orderId.length() > 0) {

			ProductOrder order = orderService.getOrderByOrderId(orderId.trim());

			if (ObjectUtils.isEmpty(order)) {
				m.addAttribute("errorMsg", "Incorrect orderId");
				m.addAttribute("orderDetls", null);
			} else {
				m.addAttribute("orderDetls", order);
			}

			m.addAttribute("srch", true);

		} else {
//			List<ProductOrder> allOrders = orderService.getAllOrders();
//			m.addAttribute("orders", allOrders);
//			m.addAttribute("srch", false);

			Page<ProductOrder> page = orderService.getAllOrdersPagination(pageNo, pageSize);
			m.addAttribute("orders", page);
			m.addAttribute("srch", false);

			m.addAttribute("pageNo", page.getNumber());
			m.addAttribute("pageSize", pageSize);
			m.addAttribute("totalElements", page.getTotalElements());
			m.addAttribute("totalPages", page.getTotalPages());
			m.addAttribute("isFirst", page.isFirst());
			m.addAttribute("isLast", page.isLast());

		}

		return "/admin/orders";
	}

	@GetMapping("/add-admin")
	public String loadAdminAdd() {

		return "/admin/add_admin";

	}

	@PostMapping("/save-admin")
	public String saveAdmin(@ModelAttribute UserDetls user, @RequestParam("img") MultipartFile file,
			RedirectAttributes redirectAttributes) throws IOException {

		String imageName = file.isEmpty() ? "default.jpg" : file.getOriginalFilename();
		user.setProfileImage(imageName);

		UserDetls saveUser = userService.saveAdmin(user);

		if (!ObjectUtils.isEmpty(saveUser)) {

			if (!file.isEmpty()) {
				File saveFile = new ClassPathResource("static/img/profile_img").getFile();

				Path path = Paths.get(saveFile.getAbsolutePath() + File.separator + file.getOriginalFilename());

				Files.copy(file.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
			}

//          SUCCESS MESSAGE
			redirectAttributes.addFlashAttribute("succMsg", "Register successfully");

		} else {
			redirectAttributes.addFlashAttribute("errorMsg", "Something went wrong");
		}

		return "redirect:/admin/add-admin";
	}
	
	@GetMapping("/profile")
	public String profile() {
		
		return "/admin/profile";
	}
	
	@PostMapping("update-profile")
	public String updateProfile(@ModelAttribute UserDetls user, @RequestParam MultipartFile img, RedirectAttributes redirectAttributes) {
		UserDetls updateUserProfile = userService.updateUserProfile(user, img);
		if (!ObjectUtils.isEmpty(updateUserProfile)) {
			redirectAttributes.addFlashAttribute("succMsg", "Profile Updated");
		} else {
			redirectAttributes.addFlashAttribute("errorMsg", "Profile not updated");
		}
		return "redirect:/admin/profile";
		
	}
	
	@PostMapping("/change-password")
	public String changePassword(@RequestParam String newPassword, @RequestParam String currentPassword, Principal p, RedirectAttributes redirectAttributes) {
		
		UserDetls loggedInUserDetails = commonUtil.getLoggedInUserDetails(p);
		
		boolean matches = passwordEncoder.matches(currentPassword, loggedInUserDetails.getPassword());
		if(matches) {
			String encodePassword = passwordEncoder.encode(newPassword);
			loggedInUserDetails.setPassword(encodePassword);
			UserDetls updateUser = userService.updateUser(loggedInUserDetails);
			if(ObjectUtils.isEmpty(updateUser)) {
				redirectAttributes.addFlashAttribute("errorMsg", "Password not updated !! Error in server");
			}
			else {
				redirectAttributes.addFlashAttribute("succMsg", "Password Updated successfully");
			}
		}
		else {
			redirectAttributes.addFlashAttribute("errorMsg", "Current Password incorrect");
		}
		return "redirect:/admin/profile";
	}

}
