package com.retail.customershoppingapp.ui.home;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import com.retail.customershoppingapp.R;
import com.retail.customershoppingapp.databinding.FragmentHomeBinding;
import com.retail.customershoppingapp.model.BannerResponse;
import com.retail.customershoppingapp.model.product.ProductResponse;
import com.retail.customershoppingapp.model.product.VariantResponse;
import com.retail.customershoppingapp.network.Resource;
import com.retail.customershoppingapp.repository.BannerRepository;
import com.retail.customershoppingapp.session.SessionManager;
import com.retail.customershoppingapp.ui.cart.CartViewModel;
import com.retail.customershoppingapp.ui.product.ProductAdapter;
import com.retail.customershoppingapp.ui.product.ProductDetailActivity;
import com.retail.customershoppingapp.ui.product.ProductListActivity;
import com.retail.customershoppingapp.ui.product.ProductViewModel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class HomeFragment extends Fragment
        implements ProductAdapter.OnProductClickListener,
        CategoryAdapter.OnCategoryClickListener,
        HomeBannerAdapter.OnBannerClickListener {

    private static final long BANNER_AUTO_SCROLL_MS = 4500L;
    private static final int PAGE_SIZE = 20;

    private FragmentHomeBinding binding;
    private ProductViewModel productViewModel;
    private CartViewModel cartViewModel;
    private BannerRepository bannerRepository;
    private ProductAdapter productAdapter;
    private ProductAdapter dealsAdapter;
    private CategoryAdapter categoryAdapter;
    private HomeBannerAdapter bannerAdapter;
    private ObjectAnimator shimmerAnimator;

    // Pagination state
    private int currentPage = 0;
    private boolean isLoading = false;
    private boolean isLastPage = false;
    private int loadGeneration = 0;
    private final List<ProductResponse> allProducts = new ArrayList<>();
    private final Set<Long> loadedProductIds = new HashSet<>();
    private final Set<String> categorySet = new HashSet<>();

    private final Handler bannerHandler = new Handler(Looper.getMainLooper());
    private int currentBannerCount = 0;

    private final Runnable bannerAutoScrollRunnable = new Runnable() {
        @Override
        public void run() {
            if (binding == null || currentBannerCount <= 1) return;
            int nextItem = (binding.vpHomeBanners.getCurrentItem() + 1) % currentBannerCount;
            binding.vpHomeBanners.setCurrentItem(nextItem, true);
            bannerHandler.postDelayed(this, BANNER_AUTO_SCROLL_MS);
        }
    };

    private final ViewPager2.OnPageChangeCallback bannerPageCallback = new ViewPager2.OnPageChangeCallback() {
        @Override
        public void onPageSelected(int position) {
            updateBannerDots(position);
            restartBannerAutoScroll();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        productViewModel = new ViewModelProvider(this).get(ProductViewModel.class);
        cartViewModel = new ViewModelProvider(requireActivity()).get(CartViewModel.class);
        bannerRepository = new BannerRepository(requireContext());

        SessionManager sm = new SessionManager(requireContext());
        if (!sm.getUserName().isEmpty()) {
            binding.tvDeliveryLocation.setText("Deliver to: " + sm.getUserName() + " • Wholesale Account");
        }

        setupBannerCarousel();
        setupRecyclerViews();
        setupInfiniteScroll();
        setupSearchAndActions();
        loadData();

        binding.swipeRefresh.setOnRefreshListener(this::loadData);
        binding.btnRetry.setOnClickListener(v -> loadData());
    }

    private void setupBannerCarousel() {
        bannerAdapter = new HomeBannerAdapter(this);
        binding.vpHomeBanners.setAdapter(bannerAdapter);
        binding.vpHomeBanners.registerOnPageChangeCallback(bannerPageCallback);
        // Show default fallback immediately until live banners arrive
        renderBanners(getFallbackBanners());
    }

    private List<BannerResponse> getFallbackBanners() {
        List<BannerResponse> defaults = new ArrayList<>();
        defaults.add(new BannerResponse("WHOLESALE MEGA MELA", "Amul Comfy All Products",
                "Up to 25% margin on bulk innerwear & apparel packs", "Explore Lots →", "ALL_PRODUCTS"));
        defaults.add(new BannerResponse("DIRECT MILL DISPATCH", "Dixcy Scott All Products",
                "Order in set-wise packs directly from verified sellers", "Explore Lots →", "ALL_PRODUCTS"));
        defaults.add(new BannerResponse("GST INVOICE READY", "Ladies and Gents Garments",
                "Negotiate custom rates with sellers before confirmation", "Explore Lots →", "ALL_PRODUCTS"));
        return defaults;
    }

    private void loadBanners() {
        bannerRepository.getActiveHomeBanners().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null || binding == null) return;
            if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                if (resource.data.isEmpty()) {
                    // Admin intentionally disabled all banners -> hide banner space cleanly
                    binding.cardHeroBanner.setVisibility(View.GONE);
                    currentBannerCount = 0;
                    bannerHandler.removeCallbacks(bannerAutoScrollRunnable);
                } else {
                    binding.cardHeroBanner.setVisibility(View.VISIBLE);
                    renderBanners(resource.data);
                }
            }
            // On network ERROR, existing fallback banners stay visible gracefully
        });
    }

    private void renderBanners(List<BannerResponse> banners) {
        if (binding == null) return;
        currentBannerCount = banners.size();
        bannerAdapter.setBanners(banners);
        buildBannerDots(currentBannerCount, 0);
        binding.vpHomeBanners.setCurrentItem(0, false);
        restartBannerAutoScroll();
    }

    private void buildBannerDots(int count, int activeIndex) {
        if (binding == null) return;
        binding.layoutBannerDots.removeAllViews();
        if (count <= 1) return;

        float density = getResources().getDisplayMetrics().density;
        int dotHeight = (int) (6 * density);
        int marginEnd = (int) (4 * density);

        for (int i = 0; i < count; i++) {
            View dot = new View(requireContext());
            int dotWidth = (int) ((i == activeIndex ? 16 : 6) * density);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dotWidth, dotHeight);
            lp.setMarginEnd(marginEnd);
            dot.setLayoutParams(lp);
            dot.setBackgroundResource(i == activeIndex ? R.drawable.bg_search_pill : R.drawable.bg_circle_surface);
            if (i == activeIndex) {
                dot.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.accent_cta));
                dot.setAlpha(1.0f);
            } else {
                dot.setAlpha(0.55f);
            }
            binding.layoutBannerDots.addView(dot);
        }
    }

    private void updateBannerDots(int activeIndex) {
        buildBannerDots(currentBannerCount, activeIndex);
    }

    private void restartBannerAutoScroll() {
        bannerHandler.removeCallbacks(bannerAutoScrollRunnable);
        if (currentBannerCount > 1) {
            bannerHandler.postDelayed(bannerAutoScrollRunnable, BANNER_AUTO_SCROLL_MS);
        }
    }

    @Override
    public void onBannerClick(BannerResponse banner) {
        if (banner == null) return;
        String actionType = banner.getActionType() != null ? banner.getActionType().trim().toUpperCase() : "ALL_PRODUCTS";
        String value = banner.getActionValue() != null ? banner.getActionValue().trim() : "";

        switch (actionType) {
            case "NONE":
                return;
            case "CATEGORY":
                if (!value.isEmpty()) {
                    onCategoryClick(value);
                } else {
                    startActivity(new Intent(requireContext(), ProductListActivity.class));
                }
                break;
            case "SEARCH":
                openProductListWithSearch(value);
                break;
            case "PRODUCT":
                try {
                    long productId = Long.parseLong(value);
                    Intent intent = new Intent(requireContext(), ProductDetailActivity.class);
                    intent.putExtra("product_id", productId);
                    startActivity(intent);
                } catch (NumberFormatException ex) {
                    startActivity(new Intent(requireContext(), ProductListActivity.class));
                }
                break;
            default:
                startActivity(new Intent(requireContext(), ProductListActivity.class));
                break;
        }
    }

    private void setupRecyclerViews() {
        productAdapter = new ProductAdapter(this);
        binding.rvProducts.setAdapter(productAdapter);

        dealsAdapter = new ProductAdapter(this);
        binding.rvDeals.setAdapter(dealsAdapter);

        categoryAdapter = new CategoryAdapter(this);
        binding.rvCategories.setAdapter(categoryAdapter);
    }

    private void setupInfiniteScroll() {
        binding.nestedScrollView.setOnScrollChangeListener(
                (NestedScrollView.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                    if (scrollY > oldScrollY && !isLoading && !isLastPage) {
                        View lastChild = v.getChildAt(v.getChildCount() - 1);
                        if (lastChild != null) {
                            int distanceToBottom = lastChild.getBottom() - (v.getHeight() + scrollY);
                            if (distanceToBottom <= 300) {
                                currentPage++;
                                loadProductsPage(currentPage);
                            }
                        }
                    }
                }
        );
    }

    private void setupSearchAndActions() {
        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = binding.etSearch.getText() != null ? binding.etSearch.getText().toString().trim() : "";
                openProductListWithSearch(query);
                return true;
            }
            return false;
        });

        View.OnClickListener openAllProducts = v ->
                startActivity(new Intent(requireContext(), ProductListActivity.class));

        binding.tvViewAllDeals.setOnClickListener(openAllProducts);
        binding.tvViewAllProducts.setOnClickListener(openAllProducts);
        binding.tvViewAllCategories.setOnClickListener(openAllProducts);

        binding.ivSearchMic.setOnClickListener(v -> openProductListWithSearch(""));
        binding.ivSearchCamera.setOnClickListener(v -> openProductListWithSearch(""));
        binding.btnHeaderNotifications.setOnClickListener(v ->
                com.retail.customershoppingapp.utils.NotificationHelper.checkAndShowNotifications(requireContext(), true)
        );
    }

    private void startShimmer() {
        if (binding == null) return;
        binding.layoutShimmer.setVisibility(View.VISIBLE);
        if (shimmerAnimator == null) {
            shimmerAnimator = ObjectAnimator.ofFloat(binding.layoutShimmer, "alpha", 1.0f, 0.45f);
            shimmerAnimator.setDuration(750);
            shimmerAnimator.setRepeatMode(ValueAnimator.REVERSE);
            shimmerAnimator.setRepeatCount(ValueAnimator.INFINITE);
        }
        if (!shimmerAnimator.isRunning()) {
            shimmerAnimator.start();
        }
    }

    private void stopShimmer() {
        if (shimmerAnimator != null && shimmerAnimator.isRunning()) {
            shimmerAnimator.cancel();
        }
        if (binding != null) {
            binding.layoutShimmer.setAlpha(1.0f);
            binding.layoutShimmer.setVisibility(View.GONE);
        }
    }

    private void loadData() {
        loadBanners();

        loadGeneration++;
        currentPage = 0;
        isLastPage = false;
        isLoading = false;
        allProducts.clear();
        loadedProductIds.clear();
        categorySet.clear();

        loadProductsPage(0);
        com.retail.customershoppingapp.utils.NotificationHelper.checkAndShowNotifications(requireContext(), false);
    }

    private void loadProductsPage(int page) {
        isLoading = true;
        final int requestGen = loadGeneration;

        productViewModel.fetchProducts(page, PAGE_SIZE).observe(getViewLifecycleOwner(), resource -> {
            if (resource == null || binding == null || requestGen != loadGeneration) return;

            if (resource.status == Resource.Status.LOADING) {
                if (page == 0) {
                    startShimmer();
                    binding.pbLoadMore.setVisibility(View.GONE);
                    binding.layoutError.setVisibility(View.GONE);
                } else {
                    binding.pbLoadMore.setVisibility(View.VISIBLE);
                }
            } else if (resource.status == Resource.Status.SUCCESS) {
                binding.swipeRefresh.setRefreshing(false);
                binding.pbLoadMore.setVisibility(View.GONE);
                isLoading = false;

                if (page == 0) {
                    stopShimmer();
                    binding.layoutError.setVisibility(View.GONE);
                }

                List<ProductResponse> fetched = resource.data != null ? resource.data : new ArrayList<>();
                if (fetched.size() < PAGE_SIZE) {
                    isLastPage = true;
                }

                // Filter out any duplicate items across pages
                List<ProductResponse> uniqueNewItems = new ArrayList<>();
                for (ProductResponse p : fetched) {
                    Long id = p.getId();
                    if (id == null || loadedProductIds.add(id)) {
                        uniqueNewItems.add(p);
                    }
                }

                if (page == 0) {
                    allProducts.clear();
                    allProducts.addAll(uniqueNewItems);
                    productAdapter.setProducts(allProducts);

                    List<ProductResponse> dealsList = allProducts.size() > 6
                            ? new ArrayList<>(allProducts.subList(0, 6))
                            : new ArrayList<>(allProducts);
                    if (dealsList.isEmpty()) {
                        binding.layoutDealsSection.setVisibility(View.GONE);
                    } else {
                        binding.layoutDealsSection.setVisibility(View.VISIBLE);
                        dealsAdapter.setProducts(dealsList);
                    }
                } else if (!uniqueNewItems.isEmpty()) {
                    allProducts.addAll(uniqueNewItems);
                    productAdapter.addProducts(uniqueNewItems);
                }

                for (ProductResponse p : uniqueNewItems) {
                    if (p.getCategory() != null && !p.getCategory().isEmpty()) {
                        categorySet.add(p.getCategory());
                    }
                }
                if (categorySet.isEmpty() && page == 0) {
                    categorySet.add("Undergarments");
                    categorySet.add("Apparel");
                    categorySet.add("Menswear");
                    categorySet.add("Kids Wear");
                    categorySet.add("Winter Wear");
                }
                categoryAdapter.setCategories(new ArrayList<>(categorySet));

            } else if (resource.status == Resource.Status.ERROR) {
                binding.swipeRefresh.setRefreshing(false);
                binding.pbLoadMore.setVisibility(View.GONE);
                isLoading = false;

                if (page == 0) {
                    stopShimmer();
                    binding.layoutError.setVisibility(View.VISIBLE);
                    binding.tvErrorMsg.setText(resource.message != null ? resource.message : "Failed to load products");
                } else {
                    currentPage = Math.max(0, currentPage - 1);
                    Toast.makeText(requireContext(),
                            resource.message != null ? resource.message : "Unable to load more products",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void openProductListWithSearch(String query) {
        Intent intent = new Intent(requireContext(), ProductListActivity.class);
        intent.putExtra("search_query", query);
        startActivity(intent);
    }

    @Override
    public void onProductClick(ProductResponse product) {
        Intent intent = new Intent(requireContext(), ProductDetailActivity.class);
        intent.putExtra("product_data", product);
        startActivity(intent);
    }

    @Override
    public void onAddToCartClick(ProductResponse product) {
        if (product.getVariants() != null && !product.getVariants().isEmpty()) {
            VariantResponse firstVar = product.getVariants().get(0);
            int moq = firstVar.getMinimumOrderQuantity();
            if (firstVar.getStock() < moq) {
                Toast.makeText(requireContext(), "Out of stock for minimum wholesale quantity (" + moq + ")", Toast.LENGTH_SHORT).show();
                return;
            }
            cartViewModel.addToCart(product, firstVar, moq);
            Toast.makeText(requireContext(), "Added " + moq + " unit(s) (MOQ) to Cart", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), "No variants available", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onCategoryClick(String categoryName) {
        Intent intent = new Intent(requireContext(), ProductListActivity.class);
        intent.putExtra("category_filter", categoryName);
        startActivity(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        restartBannerAutoScroll();
    }

    @Override
    public void onPause() {
        super.onPause();
        bannerHandler.removeCallbacks(bannerAutoScrollRunnable);
    }

    @Override
    public void onDestroyView() {
        bannerHandler.removeCallbacks(bannerAutoScrollRunnable);
        if (binding != null) {
            binding.vpHomeBanners.unregisterOnPageChangeCallback(bannerPageCallback);
            binding.nestedScrollView.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) null);
        }
        stopShimmer();
        super.onDestroyView();
        binding = null;
    }
}