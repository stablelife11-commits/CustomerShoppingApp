package com.retail.customershoppingapp.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.retail.customershoppingapp.databinding.ItemHomeBannerBinding;
import com.retail.customershoppingapp.model.BannerResponse;

import java.util.ArrayList;
import java.util.List;

public class HomeBannerAdapter extends RecyclerView.Adapter<HomeBannerAdapter.BannerViewHolder> {

    public interface OnBannerClickListener {
        void onBannerClick(BannerResponse banner);
    }

    private List<BannerResponse> banners = new ArrayList<>();
    private final OnBannerClickListener listener;

    public HomeBannerAdapter(OnBannerClickListener listener) {
        this.listener = listener;
    }

    public void setBanners(List<BannerResponse> newBanners) {
        this.banners = newBanners != null ? new ArrayList<>(newBanners) : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHomeBannerBinding binding = ItemHomeBannerBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new BannerViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        holder.bind(banners.get(position));
    }

    @Override
    public int getItemCount() {
        return banners.size();
    }

    class BannerViewHolder extends RecyclerView.ViewHolder {
        private final ItemHomeBannerBinding binding;

        BannerViewHolder(@NonNull ItemHomeBannerBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(BannerResponse banner) {
            boolean hasImage = banner.getImageUrl() != null && !banner.getImageUrl().trim().isEmpty();
            boolean hasTag = banner.getTag() != null && !banner.getTag().trim().isEmpty();
            boolean hasTitle = banner.getTitle() != null && !banner.getTitle().trim().isEmpty();
            boolean hasSub = banner.getSubtitle() != null && !banner.getSubtitle().trim().isEmpty();
            boolean hasButton = banner.getButtonText() != null && !banner.getButtonText().trim().isEmpty();
            boolean hasAnyText = hasTag || hasTitle || hasSub;

            if (hasImage) {
                binding.ivBannerBg.setVisibility(View.VISIBLE);
                binding.viewBannerScrim.setVisibility(hasAnyText ? View.VISIBLE : View.GONE);
                Glide.with(binding.getRoot().getContext())
                        .load(banner.getImageUrl().trim())
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .into(binding.ivBannerBg);
            } else {
                binding.ivBannerBg.setVisibility(View.GONE);
                binding.viewBannerScrim.setVisibility(View.GONE);
            }

            binding.tvBannerTag.setVisibility(hasTag ? View.VISIBLE : View.GONE);
            if (hasTag) binding.tvBannerTag.setText(banner.getTag().trim());

            binding.tvBannerTitle.setVisibility(hasTitle ? View.VISIBLE : View.GONE);
            if (hasTitle) binding.tvBannerTitle.setText(banner.getTitle().trim());

            binding.tvBannerSub.setVisibility(hasSub ? View.VISIBLE : View.GONE);
            if (hasSub) binding.tvBannerSub.setText(banner.getSubtitle().trim());

            if ("NONE".equalsIgnoreCase(banner.getActionType())) {
                binding.btnBannerExplore.setVisibility(View.GONE);
            } else if (hasButton) {
                binding.btnBannerExplore.setVisibility(View.VISIBLE);
                binding.btnBannerExplore.setText(banner.getButtonText().trim());
            } else if (!hasImage) {
                binding.btnBannerExplore.setVisibility(View.VISIBLE);
                binding.btnBannerExplore.setText("Explore Lots →");
            } else {
                // Pure image banner without explicit button text stays clean & full-clickable
                binding.btnBannerExplore.setVisibility(View.GONE);
            }

            View.OnClickListener clickAction = v -> {
                if (listener != null) listener.onBannerClick(banner);
            };
            binding.getRoot().setOnClickListener(clickAction);
            binding.btnBannerExplore.setOnClickListener(clickAction);
        }
    }
}